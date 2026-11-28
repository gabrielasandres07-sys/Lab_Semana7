package editor.io;

import model.DocumentoEdt;
import model.Parrafo;
import model.Run;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

public class edtReader {

    public DocumentoEdt leer(File archivo) throws EdtExcepcion, IOException {
        if (archivo == null) {
            throw new ArchivoNoEncontradoException("null");
        }
        return leer(archivo.toPath());
    }

    public DocumentoEdt leer(Path ruta) throws EdtExcepcion, IOException {
        byte[] datos = cargarBytesArchivo(ruta);
        return leer(datos);
    }

    public DocumentoEdt leer(byte[] datos) throws EdtExcepcion {
        if (datos == null) {
            throw new CampoInvalidoException("El arreglo de bytes no puede ser nulo.");
        }

        CabeceraEdt cabecera = parsearYValidarCabeceraEIndice(datos);

        int crcCalculado = calcularCrc(datos);
        if (crcCalculado != cabecera.getCrc32Almacenado()) {
            throw new ArchivoCorruptoException(cabecera.getCrc32Almacenado(), crcCalculado);
        }

        return deserializarDocumento(datos, cabecera, false, null);
    }

    public ResultadoRecuperacion recuperarParcial(File archivo) throws EdtExcepcion, IOException {
        if (archivo == null) {
            throw new ArchivoNoEncontradoException("null");
        }
        return recuperarParcial(archivo.toPath());
    }

    public ResultadoRecuperacion recuperarParcial(Path ruta) throws EdtExcepcion, IOException {
        byte[] datos = cargarBytesArchivo(ruta);
        return recuperarParcial(datos);
    }

    public ResultadoRecuperacion recuperarParcial(byte[] datos) throws EdtExcepcion {
        if (datos == null) {
            throw new CampoInvalidoException("El arreglo de bytes no puede ser nulo.");
        }

        CabeceraEdt cabecera = parsearYValidarCabeceraEIndice(datos);
        List<String> advertencias = new ArrayList<>();

        int crcCalculado = calcularCrc(datos);
        boolean crcValido = (crcCalculado == cabecera.getCrc32Almacenado());
        if (!crcValido) {
            advertencias.add(String.format(
                    "CRC32 no coincide (almacenado=0x%08X, calculado=0x%08X). Se inició recuperación parcial.",
                    cabecera.getCrc32Almacenado(), crcCalculado));
        }

        boolean[] textoOk = new boolean[]{false};
        DocumentoEdt doc = deserializarDocumento(datos, cabecera, true, advertencias, textoOk);
        return new ResultadoRecuperacion(doc, crcValido, textoOk[0], advertencias);
    }

    public CabeceraEdt leerCabecera(File archivo) throws EdtExcepcion, IOException {
        if (archivo == null) {
            throw new ArchivoNoEncontradoException("null");
        }
        return leerCabecera(archivo.toPath());
    }

    public CabeceraEdt leerCabecera(Path ruta) throws EdtExcepcion, IOException {
        validarExistenciaYExtension(ruta);

        try (RandomAccessFile raf = new RandomAccessFile(ruta.toFile(), "r")) {
            long tamanoArchivo = raf.length();

            if (tamanoArchivo < constantesEdt.MAGIC.length) {
                throw new ArchivoTruncadoException(
                        "El archivo tiene solo " + tamanoArchivo + " bytes (faltan bytes del número mágico).");
            }
            byte[] magic = new byte[constantesEdt.MAGIC.length];
            raf.readFully(magic);
            validarMagic(magic);

            if (tamanoArchivo < constantesEdt.TAMANO_CABECERA) {
                throw new ArchivoTruncadoException(
                        "Cabecera incompleta: se esperaban " + constantesEdt.TAMANO_CABECERA
                                + " bytes, hay " + tamanoArchivo + ".");
            }

            short version = raf.readShort();
            validarVersion(version);

            byte banderas = raf.readByte();
            validarBanderasCabecera(banderas);

            long fechaCreacion = raf.readLong();
            long fechaModificacion = raf.readLong();
            validarFechas(fechaCreacion, fechaModificacion);

            short numSecciones = raf.readShort();
            validarNumeroSecciones(numSecciones);

            long finIndice = constantesEdt.TAMANO_CABECERA
                    + (long) numSecciones * constantesEdt.TAMANO_ENTRADA_INDICE;
            long minimoNecesario = finIndice + constantesEdt.TAMANO_PIE;
            if (tamanoArchivo < minimoNecesario) {
                throw new ArchivoTruncadoException(String.format(
                        "El archivo mide %d B, pero cabecera + índice (%d secciones) + pie requieren al menos %d B.",
                        tamanoArchivo, numSecciones, minimoNecesario));
            }

            boolean comprimido = (banderas & constantesEdt.FLAG_COMPRIMIDO) != 0;
            List<entradaIndice> entradas = new ArrayList<>(numSecciones);
            Set<Byte> tiposVistos = new HashSet<>();
            for (int i = 0; i < numSecciones; i++) {
                byte tipo = raf.readByte();
                long offset = raf.readLong();
                int longAlmacenada = raf.readInt();
                int longOriginal = raf.readInt();
                entradaIndice entrada = validarEntradaIndice(
                        tipo, offset, longAlmacenada, longOriginal,
                        finIndice, tamanoArchivo, comprimido, tiposVistos);
                entradas.add(entrada);
            }

            raf.seek(tamanoArchivo - constantesEdt.TAMANO_PIE);
            int crcAlmacenado = raf.readInt();

            return new CabeceraEdt(version, banderas, fechaCreacion, fechaModificacion,
                    numSecciones, entradas, tamanoArchivo, crcAlmacenado);
        } catch (FileNotFoundException e) {
            throw new ArchivoNoEncontradoException(ruta.toString(), e);
        } catch (EOFException e) {
            throw new ArchivoTruncadoException("Fin de archivo inesperado al leer la cabecera.", e);
        }
    }

    public DocumentoEdt leerMetadatosRapido(Path ruta) throws EdtExcepcion, IOException {
        CabeceraEdt cabecera = leerCabecera(ruta);
        DocumentoEdt doc = new DocumentoEdt();
        doc.setFechaCreacion(cabecera.getFechaCreacion());
        doc.setFechaModificacion(cabecera.getFechaModificacion());
        doc.setComprimido(cabecera.isComprimido());

        entradaIndice entradaMeta = cabecera.buscarSeccion(constantesEdt.SECCION_METADATOS);
        if (entradaMeta == null) {
            return doc;
        }

        try (RandomAccessFile raf = new RandomAccessFile(ruta.toFile(), "r")) {
            raf.seek(entradaMeta.getOffset());
            byte[] almacenados = new byte[entradaMeta.getLongitudAlmacenada()];
            raf.readFully(almacenados);

            byte[] raw = cabecera.isComprimido()
                    ? descomprimirBytes(almacenados, entradaMeta.getLongitudOriginal())
                    : almacenados;
            deserializarMetadatos(raw, doc);
            return doc;
        } catch (EOFException e) {
            throw new ArchivoTruncadoException("Fin de archivo inesperado al leer la sección de metadatos.", e);
        }
    }

    private void validarExistenciaYExtension(Path ruta) throws EdtExcepcion {
        if (ruta == null) {
            throw new ArchivoNoEncontradoException("null");
        }
        if (!Files.exists(ruta) || !Files.isRegularFile(ruta)) {
            throw new ArchivoNoEncontradoException(ruta.toString());
        }
        Path nombrePath = ruta.getFileName();
        String nombre = nombrePath != null ? nombrePath.toString() : "";
        if (!nombre.toLowerCase().endsWith(constantesEdt.EXTENSION)) {
            throw new extensionValidaExcep(nombre);
        }
    }

    private byte[] cargarBytesArchivo(Path ruta) throws EdtExcepcion, IOException {
        validarExistenciaYExtension(ruta);
        try {
            return Files.readAllBytes(ruta);
        } catch (FileNotFoundException e) {
            throw new ArchivoNoEncontradoException(ruta.toString(), e);
        }
    }

    private CabeceraEdt parsearYValidarCabeceraEIndice(byte[] datos) throws EdtExcepcion {
        long tamanoArchivo = datos.length;

        if (tamanoArchivo < constantesEdt.MAGIC.length) {
            throw new ArchivoTruncadoException(
                    "El archivo tiene solo " + tamanoArchivo + " bytes (incompleto antes del número mágico).");
        }
        byte[] magic = Arrays.copyOfRange(datos, 0, constantesEdt.MAGIC.length);
        validarMagic(magic);

        if (tamanoArchivo < constantesEdt.TAMANO_CABECERA) {
            throw new ArchivoTruncadoException(
                    "Cabecera incompleta: se esperaban " + constantesEdt.TAMANO_CABECERA
                            + " bytes, hay " + tamanoArchivo + ".");
        }

        try (DataInputStream dis = new DataInputStream(new ByteArrayInputStream(datos))) {
            dis.skipBytes(constantesEdt.MAGIC.length);

            short version = dis.readShort();
            validarVersion(version);

            byte banderas = dis.readByte();
            validarBanderasCabecera(banderas);

            long fechaCreacion = dis.readLong();
            long fechaModificacion = dis.readLong();
            validarFechas(fechaCreacion, fechaModificacion);

            short numSecciones = dis.readShort();
            validarNumeroSecciones(numSecciones);

            long finIndice = constantesEdt.TAMANO_CABECERA
                    + (long) numSecciones * constantesEdt.TAMANO_ENTRADA_INDICE;
            long minimoNecesario = finIndice + constantesEdt.TAMANO_PIE;
            if (tamanoArchivo < minimoNecesario) {
                throw new ArchivoTruncadoException(String.format(
                        "El archivo mide %d B, pero cabecera + índice (%d secciones) + pie requieren al menos %d B.",
                        tamanoArchivo, numSecciones, minimoNecesario));
            }

            boolean comprimido = (banderas & constantesEdt.FLAG_COMPRIMIDO) != 0;
            List<entradaIndice> entradas = new ArrayList<>(numSecciones);
            Set<Byte> tiposVistos = new HashSet<>();
            for (int i = 0; i < numSecciones; i++) {
                byte tipo = dis.readByte();
                long offset = dis.readLong();
                int longAlmacenada = dis.readInt();
                int longOriginal = dis.readInt();
                entradaIndice entrada = validarEntradaIndice(
                        tipo, offset, longAlmacenada, longOriginal,
                        finIndice, tamanoArchivo, comprimido, tiposVistos);
                entradas.add(entrada);
            }

            int inicioPie = datos.length - constantesEdt.TAMANO_PIE;
            int crcAlmacenado = ((datos[inicioPie] & 0xFF) << 24)
                    | ((datos[inicioPie + 1] & 0xFF) << 16)
                    | ((datos[inicioPie + 2] & 0xFF) << 8)
                    | (datos[inicioPie + 3] & 0xFF);

            return new CabeceraEdt(version, banderas, fechaCreacion, fechaModificacion,
                    numSecciones, entradas, tamanoArchivo, crcAlmacenado);
        } catch (EOFException e) {
            throw new ArchivoTruncadoException("Fin de archivo inesperado al leer cabecera o índice.", e);
        } catch (IOException e) {
            throw new EdtExcepcion("Error de lectura en memoria.", e);
        }
    }

    private void validarMagic(byte[] magic) throws FormatoInvalidoException {
        if (!Arrays.equals(magic, constantesEdt.MAGIC)) {
            throw new FormatoInvalidoException(String.format(
                    "número mágico inválido [%02X %02X %02X %02X], se esperaba [45 44 54 00].",
                    magic[0] & 0xFF, magic[1] & 0xFF, magic[2] & 0xFF, magic[3] & 0xFF));
        }
    }

    private void validarVersion(short version) throws VersionNoSoportadaException {
        if (version != constantesEdt.VERSION_ACTUAL) {
            throw new VersionNoSoportadaException(version);
        }
    }

    private void validarBanderasCabecera(byte banderas) throws CampoInvalidoException {
        if ((banderas & ~constantesEdt.MASCARA_BANDERAS_CABECERA) != 0) {
            throw new CampoInvalidoException(String.format(
                    "Banderas de cabecera con bits no definidos: 0x%02X", banderas & 0xFF));
        }
        if ((banderas & constantesEdt.FLAG_CIFRADO) != 0) {
            throw new CampoInvalidoException(
                    "El archivo indica secciones cifradas (bit 1 activo), no soportado sin clave en esta versión.");
        }
    }

    private void validarFechas(long fechaCreacion, long fechaModificacion) throws CampoInvalidoException {
        if (fechaCreacion < 0 || fechaModificacion < 0) {
            throw new CampoInvalidoException("Las marcas de tiempo en la cabecera no pueden ser negativas.");
        }
    }

    private void validarNumeroSecciones(short numSecciones) throws CampoInvalidoException {
        if (numSecciones < constantesEdt.MIN_SECCIONES || numSecciones > constantesEdt.MAX_SECCIONES) {
            throw new CampoInvalidoException(String.format(
                    "Número de secciones fuera de rango (%d..%d): %d",
                    constantesEdt.MIN_SECCIONES, constantesEdt.MAX_SECCIONES, numSecciones));
        }
    }

    private entradaIndice validarEntradaIndice(
            byte tipo, long offset, int longAlmacenada, int longOriginal,
            long finIndice, long tamanoArchivo, boolean comprimido, Set<Byte> tiposVistos)
            throws EdtExcepcion {

        if (!constantesEdt.esTipoSeccionValido(tipo)) {
            throw new CampoInvalidoException("Tipo de sección desconocido en índice: " + (tipo & 0xFF));
        }
        if (!tiposVistos.add(tipo)) {
            throw new CampoInvalidoException("Tipo de sección duplicado en índice: "
                    + constantesEdt.nombreSeccion(tipo));
        }
        if (longAlmacenada < 0) {
            throw new CampoInvalidoException("Longitud almacenada negativa en sección "
                    + constantesEdt.nombreSeccion(tipo) + ": " + longAlmacenada);
        }
        if (longOriginal < 0 || longOriginal > constantesEdt.MAX_LONGITUD_ORIGINAL) {
            throw new CampoInvalidoException("Longitud original fuera de rango (0..64 MB) en sección "
                    + constantesEdt.nombreSeccion(tipo) + ": " + longOriginal);
        }
        if (!comprimido && longAlmacenada != longOriginal) {
            throw new CampoInvalidoException(String.format(
                    "Sin compresión, longitud almacenada (%d) debe igualar longitud original (%d) en sección %s.",
                    longAlmacenada, longOriginal, constantesEdt.nombreSeccion(tipo)));
        }
        if (offset < finIndice) {
            throw new CampoInvalidoException(String.format(
                    "Offset de sección %s (%d) se solapa con la cabecera o el índice (fin=%d).",
                    constantesEdt.nombreSeccion(tipo), offset, finIndice));
        }
        long limiteDatos = tamanoArchivo - constantesEdt.TAMANO_PIE;
        if (offset > limiteDatos || (long) longAlmacenada > (limiteDatos - offset)) {
            throw new ArchivoTruncadoException(String.format(
                    "La sección %s (offset=%d, longitud=%d) excede el tamaño real del archivo (%d B).",
                    constantesEdt.nombreSeccion(tipo), offset, longAlmacenada, tamanoArchivo));
        }

        return new entradaIndice(tipo, offset, longAlmacenada, longOriginal);
    }

    private int calcularCrc(byte[] datos) {
        CRC32 crc32 = new CRC32();
        int longitudBloque = datos.length - constantesEdt.TAMANO_CABECERA - constantesEdt.TAMANO_PIE;
        crc32.update(datos, constantesEdt.OFFSET_INDICE, longitudBloque);
        return (int) crc32.getValue();
    }

    private DocumentoEdt deserializarDocumento(byte[] datos, CabeceraEdt cabecera,
                                               boolean modoParcial, List<String> advertencias)
            throws EdtExcepcion {
        return deserializarDocumento(datos, cabecera, modoParcial, advertencias, new boolean[]{false});
    }

    private DocumentoEdt deserializarDocumento(byte[] datos, CabeceraEdt cabecera,
                                               boolean modoParcial, List<String> advertencias,
                                               boolean[] textoOk)
            throws EdtExcepcion {
        DocumentoEdt doc = new DocumentoEdt();
        doc.setFechaCreacion(cabecera.getFechaCreacion());
        doc.setFechaModificacion(cabecera.getFechaModificacion());
        doc.setComprimido(cabecera.isComprimido());

        Map<Byte, entradaIndice> porTipo = new HashMap<>();
        for (entradaIndice e : cabecera.getIndice()) {
            porTipo.put(e.getTipo(), e);
        }

        entradaIndice eMeta = porTipo.get(constantesEdt.SECCION_METADATOS);
        if (eMeta != null) {
            procesarSeccion(datos, cabecera.isComprimido(), eMeta, modoParcial, advertencias,
                    raw -> deserializarMetadatos(raw, doc));
        }

        entradaIndice eTexto = porTipo.get(constantesEdt.SECCION_TEXTO);
        if (eTexto != null) {
            boolean ok = procesarSeccion(datos, cabecera.isComprimido(), eTexto, modoParcial, advertencias,
                    raw -> deserializarTexto(raw, doc));
            textoOk[0] = ok;
        }

        entradaIndice eEstilos = porTipo.get(constantesEdt.SECCION_ESTILOS);
        if (eEstilos != null) {
            procesarSeccion(datos, cabecera.isComprimido(), eEstilos, modoParcial, advertencias,
                    raw -> deserializarEstilos(raw, doc));
        }

        entradaIndice eParrafos = porTipo.get(constantesEdt.SECCION_PARRAFOS);
        if (eParrafos != null) {
            procesarSeccion(datos, cabecera.isComprimido(), eParrafos, modoParcial, advertencias,
                    raw -> deserializarParrafos(raw, doc));
        }

        return doc;
    }

    @FunctionalInterface
    private interface ConsumidorSeccion {
        void aceptar(byte[] raw) throws EdtExcepcion;
    }

    private boolean procesarSeccion(byte[] datos, boolean comprimido, entradaIndice entrada,
                                    boolean modoParcial, List<String> advertencias,
                                    ConsumidorSeccion deserializador) throws EdtExcepcion {
        try {
            int offset = (int) entrada.getOffset();
            int len = entrada.getLongitudAlmacenada();
            byte[] almacenados = Arrays.copyOfRange(datos, offset, offset + len);
            byte[] raw = comprimido
                    ? descomprimirBytes(almacenados, entrada.getLongitudOriginal())
                    : almacenados;
            deserializador.aceptar(raw);
            return true;
        } catch (EdtExcepcion e) {
            if (!modoParcial) {
                throw e;
            }
            if (advertencias != null) {
                advertencias.add("No se pudo recuperar la sección " + entrada.getNombreSeccion()
                        + ": " + e.getMessage());
            }
            return false;
        }
    }

    private void deserializarMetadatos(byte[] raw, DocumentoEdt doc) throws EdtExcepcion {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(raw);
             DataInputStream dis = new DataInputStream(bais)) {
            String autor = leerStringUtf8(dis, bais);
            String titulo = leerStringUtf8(dis, bais);
            doc.setAutor(autor);
            doc.setTitulo(titulo);
        } catch (EOFException e) {
            throw new ArchivoTruncadoException("Sección de metadatos incompleta.", e);
        } catch (IOException e) {
            throw new EdtExcepcion("Error al leer la sección de metadatos.", e);
        }
    }

    private void deserializarTexto(byte[] raw, DocumentoEdt doc) throws EdtExcepcion {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(raw);
             DataInputStream dis = new DataInputStream(bais)) {
            String texto = leerStringUtf8(dis, bais);
            doc.setTexto(texto);
        } catch (EOFException e) {
            throw new ArchivoTruncadoException("Sección de texto incompleta.", e);
        } catch (IOException e) {
            throw new EdtExcepcion("Error al leer la sección de texto.", e);
        }
    }

    private void deserializarEstilos(byte[] raw, DocumentoEdt doc) throws EdtExcepcion {
        int longitudTexto = doc.getTexto().length();
        try (ByteArrayInputStream bais = new ByteArrayInputStream(raw);
             DataInputStream dis = new DataInputStream(bais)) {
            int numRuns = dis.readInt();
            validarCantidad(numRuns, constantesEdt.MIN_BYTES_RUN, bais.available(), "runs de estilos");
            List<Run> runs = new ArrayList<>(numRuns);
            for (int i = 0; i < numRuns; i++) {
                runs.add(leerRun(dis, bais, longitudTexto));
            }
            doc.setRuns(runs);
        } catch (EOFException e) {
            throw new ArchivoTruncadoException("Sección de estilos incompleta.", e);
        } catch (IOException e) {
            throw new EdtExcepcion("Error al leer la sección de estilos.", e);
        }
    }

    private Run leerRun(DataInputStream dis, ByteArrayInputStream bais, int longitudTexto)
            throws EdtExcepcion, IOException {
        int inicio = dis.readInt();
        int longitud = dis.readInt();
        if (inicio < 0 || longitud < 0 || (long) inicio + longitud > longitudTexto) {
            throw new CampoInvalidoException(String.format(
                    "Run fuera de los límites del texto (inicio=%d, longitud=%d, longitudTexto=%d).",
                    inicio, longitud, longitudTexto));
        }

        String fuente = leerStringUtf8(dis, bais);
        short tamano = dis.readShort();
        if (tamano < constantesEdt.MIN_TAMANO_FUENTE || tamano > constantesEdt.MAX_TAMANO_FUENTE) {
            throw new CampoInvalidoException(String.format(
                    "Tamaño de fuente fuera de rango (%d..%d): %d",
                    constantesEdt.MIN_TAMANO_FUENTE, constantesEdt.MAX_TAMANO_FUENTE, tamano));
        }

        byte banderas = dis.readByte();
        if ((banderas & ~constantesEdt.MASCARA_ESTILOS) != 0) {
            throw new CampoInvalidoException(String.format(
                    "Banderas de estilo con bits no definidos: 0x%02X", banderas & 0xFF));
        }

        int r = dis.readUnsignedByte();
        int g = dis.readUnsignedByte();
        int b = dis.readUnsignedByte();
        int resR = dis.readUnsignedByte();
        int resG = dis.readUnsignedByte();
        int resB = dis.readUnsignedByte();

        int color = (r << 16) | (g << 8) | b;
        int resaltado = (resR << 16) | (resG << 8) | resB;

        return new Run(inicio, longitud, fuente, tamano, banderas & 0xFF, color, resaltado);
    }

    private void deserializarParrafos(byte[] raw, DocumentoEdt doc) throws EdtExcepcion {
        int longitudTexto = doc.getTexto().length();
        try (ByteArrayInputStream bais = new ByteArrayInputStream(raw);
             DataInputStream dis = new DataInputStream(bais)) {
            int numParrafos = dis.readInt();
            validarCantidad(numParrafos, constantesEdt.BYTES_PARRAFO, bais.available(), "párrafos");
            List<Parrafo> parrafos = new ArrayList<>(numParrafos);
            for (int i = 0; i < numParrafos; i++) {
                int inicio = dis.readInt();
                if (inicio < 0 || inicio > longitudTexto) {
                    throw new CampoInvalidoException(String.format(
                            "Inicio de párrafo fuera de rango (0..%d): %d", longitudTexto, inicio));
                }
                byte alineacion = dis.readByte();
                if (alineacion < constantesEdt.ALINEACION_IZQUIERDA
                        || alineacion > constantesEdt.ALINEACION_JUSTIFICADO) {
                    throw new CampoInvalidoException("Alineación de párrafo inválida: " + alineacion);
                }
                float interlineado = dis.readFloat();
                if (Float.isNaN(interlineado) || Float.isInfinite(interlineado) || interlineado <= 0f) {
                    throw new CampoInvalidoException("Interlineado inválido: " + interlineado);
                }
                byte tipoLista = dis.readByte();
                if (tipoLista < constantesEdt.LISTA_NINGUNA || tipoLista > constantesEdt.LISTA_NUMERADA) {
                    throw new CampoInvalidoException("Tipo de lista inválido: " + tipoLista);
                }
                parrafos.add(new Parrafo(inicio, alineacion, interlineado, tipoLista));
            }
            doc.setParrafos(parrafos);
        } catch (EOFException e) {
            throw new ArchivoTruncadoException("Sección de párrafos incompleta.", e);
        } catch (IOException e) {
            throw new EdtExcepcion("Error al leer la sección de párrafos.", e);
        }
    }

    private void validarCantidad(int cantidad, int bytesMinPorElemento, int bytesDisponibles, String nombre)
            throws CampoInvalidoException {
        if (cantidad < 0) {
            throw new CampoInvalidoException("Cantidad negativa de " + nombre + ": " + cantidad);
        }
        long bytesMinimos = (long) cantidad * bytesMinPorElemento;
        if (bytesMinimos > bytesDisponibles) {
            throw new CampoInvalidoException(String.format(
                    "Cantidad absurda de %s (%d): requeriría al menos %d B, pero solo quedan %d B en la sección.",
                    nombre, cantidad, bytesMinimos, bytesDisponibles));
        }
    }

    static String leerStringUtf8(DataInputStream dis, ByteArrayInputStream bais)
            throws EdtExcepcion, IOException {
        int longitudBytes = dis.readInt();
        if (longitudBytes < 0) {
            throw new CampoInvalidoException("Longitud de cadena negativa: " + longitudBytes);
        }
        if (longitudBytes > bais.available()) {
            throw new ArchivoTruncadoException(String.format(
                    "Longitud de cadena (%d B) excede los bytes disponibles en la sección (%d B).",
                    longitudBytes, bais.available()));
        }
        if (longitudBytes == 0) {
            return "";
        }
        byte[] bytes = new byte[longitudBytes];
        dis.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    static byte[] descomprimirBytes(byte[] comprimidos, int longitudOriginal) throws EdtExcepcion {
        if (longitudOriginal < 0 || longitudOriginal > constantesEdt.MAX_LONGITUD_ORIGINAL) {
            throw new CampoInvalidoException("Longitud original inválida para descompresión: " + longitudOriginal);
        }

        Inflater inflater = new Inflater();
        try {
            inflater.setInput(comprimidos);
            ByteArrayOutputStream baos = new ByteArrayOutputStream(Math.min(longitudOriginal, 65536));
            byte[] buffer = new byte[4096];
            int total = 0;

            while (!inflater.finished()) {
                int leidos = inflater.inflate(buffer);
                if (leidos > 0) {
                    total += leidos;
                    if (total > longitudOriginal) {
                        throw new ArchivoCorruptoException(
                                "Los datos descomprimidos exceden la longitud original declarada ("
                                        + longitudOriginal + " B).", null);
                    }
                    baos.write(buffer, 0, leidos);
                } else {
                    if (inflater.finished()) {
                        break;
                    }
                    if (inflater.needsDictionary()) {
                        throw new ArchivoCorruptoException("Flujo comprimido requiere diccionario no soportado.", null);
                    }
                    if (inflater.needsInput()) {
                        throw new ArchivoTruncadoException("Flujo comprimido incompleto antes de finalizar.");
                    }
                }
            }

            if (total != longitudOriginal) {
                throw new ArchivoCorruptoException(String.format(
                        "Longitud descomprimida (%d B) no coincide con la declarada (%d B).",
                        total, longitudOriginal), null);
            }
            return baos.toByteArray();
        } catch (DataFormatException e) {
            throw new ArchivoCorruptoException("Flujo zlib corrupto al descomprimir sección.", e);
        } finally {
            inflater.end();
        }
    }
}
