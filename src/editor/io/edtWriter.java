package editor.io;

import editor.model.Celda;
import editor.model.DocumentoEdt;
import editor.model.Parrafo;
import editor.model.Run;
import editor.model.TablaEdt;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

public class edtWriter {

    private static final class SeccionSerializada {

        final byte tipo;
        final byte[] datosAlmacenados;
        final int longitudOriginal;

        SeccionSerializada(byte tipo, byte[] datosAlmacenados, int longitudOriginal) {
            this.tipo = tipo;
            this.datosAlmacenados = datosAlmacenados;
            this.longitudOriginal = longitudOriginal;
        }
    }

    public void escribir(DocumentoEdt documento, File archivo) throws EdtException, IOException {
        escribir(documento, archivo, documento != null && documento.isComprimido());
    }

    public void escribir(DocumentoEdt documento, File archivo, boolean comprimir) throws EdtException, IOException {
        if (archivo == null) {
            throw new CampoInvalidoException("El archivo de destino no puede ser nulo.");
        }
        validarExtension(archivo.getName());
        byte[] bytes = escribirBytes(documento, comprimir);
        File padre = archivo.getParentFile();
        if (padre != null && !padre.exists()) {
            padre.mkdirs();
        }
        try (FileOutputStream fos = new FileOutputStream(archivo)) {
            fos.write(bytes);
        }
    }

    public void escribir(DocumentoEdt documento, Path ruta, boolean comprimir) throws EdtException, IOException {
        if (ruta == null) {
            throw new CampoInvalidoException("La ruta de destino no puede ser nula.");
        }
        escribir(documento, ruta.toFile(), comprimir);
    }

    public byte[] escribirBytes(DocumentoEdt documento, boolean comprimir) throws EdtException {
        return escribirBytesConFecha(documento, comprimir, System.currentTimeMillis());
    }

    public byte[] escribirBytesConFecha(DocumentoEdt documento, boolean comprimir, long fechaModificacion)
            throws EdtException {
        if (documento == null) {
            throw new CampoInvalidoException("El documento no puede ser nulo.");
        }
        if (fechaModificacion < 0) {
            throw new CampoInvalidoException("La fecha de modificación no puede ser negativa: " + fechaModificacion);
        }

        validarDocumento(documento);

        long fechaCreacion = documento.getFechaCreacion();
        if (fechaCreacion <= 0) {
            fechaCreacion = fechaModificacion;
            documento.setFechaCreacion(fechaCreacion);
        }
        documento.setFechaModificacion(fechaModificacion);
        documento.setComprimido(comprimir);

        try {

            List<SeccionSerializada> secciones = new ArrayList<>(5);
            secciones.add(empaquetarSeccion(ConstantesEdt.SECCION_METADATOS, serializarMetadatos(documento), comprimir));
            secciones.add(empaquetarSeccion(ConstantesEdt.SECCION_TEXTO, serializarTexto(documento), comprimir));
            secciones.add(empaquetarSeccion(ConstantesEdt.SECCION_ESTILOS, serializarEstilos(documento), comprimir));
            secciones.add(empaquetarSeccion(ConstantesEdt.SECCION_PARRAFOS, serializarParrafos(documento), comprimir));
            secciones.add(empaquetarSeccion(ConstantesEdt.SECCION_TABLAS, serializarTablas(documento), comprimir));

            byte[] bloqueCrc = construirIndiceYSecciones(secciones);

            CRC32 crc32 = new CRC32();
            crc32.update(bloqueCrc);
            int valorCrc = (int) crc32.getValue();

            ByteArrayOutputStream salida = new ByteArrayOutputStream(
                    ConstantesEdt.TAMANO_CABECERA + bloqueCrc.length + ConstantesEdt.TAMANO_PIE);
            DataOutputStream dos = new DataOutputStream(salida);

            dos.write(ConstantesEdt.MAGIC);
            dos.writeShort(ConstantesEdt.VERSION_ACTUAL);
            dos.writeByte(comprimir ? ConstantesEdt.FLAG_COMPRIMIDO : 0);
            dos.writeLong(fechaCreacion);
            dos.writeLong(fechaModificacion);
            dos.writeShort(secciones.size());

            dos.write(bloqueCrc);

            dos.writeInt(valorCrc);
            dos.flush();
            return salida.toByteArray();
        } catch (IOException e) {
            throw new EdtException("Error interno al serializar el documento EDT.", e);
        }
    }

    private void validarExtension(String nombreArchivo) throws ExtensionInvalidaException {
        if (nombreArchivo == null
                || !nombreArchivo.toLowerCase().endsWith(ConstantesEdt.EXTENSION)) {
            throw new ExtensionInvalidaException(nombreArchivo);
        }
    }

    private void validarDocumento(DocumentoEdt doc) throws CampoInvalidoException {
        String texto = doc.getTexto();
        int longitudTexto = texto.length();

        for (Run run : doc.getRuns()) {
            validarRun(run, longitudTexto);
        }

        for (Parrafo parrafo : doc.getParrafos()) {
            validarParrafo(parrafo, longitudTexto);
        }

        List<TablaEdt> tablas = doc.getTablas();
        if (tablas.size() > Short.MAX_VALUE) {
            throw new CampoInvalidoException("Demasiadas tablas: " + tablas.size());
        }
        for (TablaEdt tabla : tablas) {
            validarTabla(tabla, longitudTexto);
        }
    }

    private void validarRun(Run run, int longitudTexto) throws CampoInvalidoException {
        if (run == null) {
            throw new CampoInvalidoException("Un run de estilo no puede ser nulo.");
        }
        if (run.getInicio() < 0 || run.getLongitud() < 0
                || (long) run.getInicio() + run.getLongitud() > longitudTexto) {
            throw new CampoInvalidoException(String.format(
                    "Run fuera de los límites del texto (inicio=%d, longitud=%d, longitudTexto=%d).",
                    run.getInicio(), run.getLongitud(), longitudTexto));
        }
        if (run.getTamano() < ConstantesEdt.MIN_TAMANO_FUENTE
                || run.getTamano() > ConstantesEdt.MAX_TAMANO_FUENTE) {
            throw new CampoInvalidoException("Tamaño de fuente fuera de rango (6..200): " + run.getTamano());
        }
        if ((run.getBanderas() & ~ConstantesEdt.MASCARA_ESTILOS) != 0) {
            throw new CampoInvalidoException(String.format(
                    "Banderas de estilo con bits no definidos: 0x%02X", run.getBanderas() & 0xFF));
        }
    }

    private void validarParrafo(Parrafo parrafo, int longitudTexto) throws CampoInvalidoException {
        if (parrafo == null) {
            throw new CampoInvalidoException("Un párrafo no puede ser nulo.");
        }
        if (parrafo.getInicio() < 0 || parrafo.getInicio() > longitudTexto) {
            throw new CampoInvalidoException("Inicio de párrafo fuera de rango: " + parrafo.getInicio());
        }
        if (parrafo.getAlineacion() < ConstantesEdt.ALINEACION_IZQUIERDA
                || parrafo.getAlineacion() > ConstantesEdt.ALINEACION_JUSTIFICADO) {
            throw new CampoInvalidoException("Alineación de párrafo inválida: " + parrafo.getAlineacion());
        }
        if (Float.isNaN(parrafo.getInterlineado()) || Float.isInfinite(parrafo.getInterlineado())
                || parrafo.getInterlineado() <= 0f) {
            throw new CampoInvalidoException("Interlineado inválido: " + parrafo.getInterlineado());
        }
        if (parrafo.getTipoLista() < ConstantesEdt.LISTA_NINGUNA
                || parrafo.getTipoLista() > ConstantesEdt.LISTA_NUMERADA) {
            throw new CampoInvalidoException("Tipo de lista inválido: " + parrafo.getTipoLista());
        }
    }

    private void validarTabla(TablaEdt tabla, int longitudTexto) throws CampoInvalidoException {
        if (tabla == null) {
            throw new CampoInvalidoException("Una tabla no puede ser nula.");
        }
        if (tabla.getPosicion() < 0 || tabla.getPosicion() > longitudTexto) {
            throw new CampoInvalidoException("Posición de tabla fuera de rango: " + tabla.getPosicion());
        }
        if (tabla.getFilas() < ConstantesEdt.MIN_FILAS || tabla.getFilas() > ConstantesEdt.MAX_FILAS) {
            throw new CampoInvalidoException("Filas de tabla fuera de rango (1..50): " + tabla.getFilas());
        }
        if (tabla.getColumnas() < ConstantesEdt.MIN_COLUMNAS || tabla.getColumnas() > ConstantesEdt.MAX_COLUMNAS) {
            throw new CampoInvalidoException("Columnas de tabla fuera de rango (1..20): " + tabla.getColumnas());
        }
        short[] anchos = tabla.getAnchosColumnas();
        if (anchos == null || anchos.length != tabla.getColumnas()) {
            throw new CampoInvalidoException("Cantidad de anchos de columna inconsistente con columnas.");
        }
        for (short ancho : anchos) {
            if (ancho < 0) {
                throw new CampoInvalidoException("Ancho de columna negativo: " + ancho);
            }
        }
        for (int f = 0; f < tabla.getFilas(); f++) {
            for (int c = 0; c < tabla.getColumnas(); c++) {
                Celda celda = tabla.getCelda(f, c);
                if (celda == null) {
                    throw new CampoInvalidoException("Celda nula en (" + f + "," + c + ").");
                }
                if (celda.getAlineacion() < ConstantesEdt.ALINEACION_IZQUIERDA
                        || celda.getAlineacion() > ConstantesEdt.ALINEACION_JUSTIFICADO) {
                    throw new CampoInvalidoException("Alineación de celda inválida: " + celda.getAlineacion());
                }
                int lenCelda = celda.getTexto().length();
                for (Run run : celda.getRuns()) {
                    validarRun(run, lenCelda);
                }
            }
        }
    }

    private SeccionSerializada empaquetarSeccion(byte tipo, byte[] raw, boolean comprimir)
            throws CampoInvalidoException {
        if (raw.length > ConstantesEdt.MAX_LONGITUD_ORIGINAL) {
            throw new CampoInvalidoException("La sección " + ConstantesEdt.nombreSeccion(tipo)
                    + " excede el límite máximo de 64 MB (" + raw.length + " B).");
        }
        byte[] almacenados = comprimir ? comprimirBytes(raw) : raw;
        return new SeccionSerializada(tipo, almacenados, raw.length);
    }

    private byte[] construirIndiceYSecciones(List<SeccionSerializada> secciones) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);

        long offsetActual = ConstantesEdt.TAMANO_CABECERA
                + (long) secciones.size() * ConstantesEdt.TAMANO_ENTRADA_INDICE;

        for (SeccionSerializada s : secciones) {
            dos.writeByte(s.tipo);
            dos.writeLong(offsetActual);
            dos.writeInt(s.datosAlmacenados.length);
            dos.writeInt(s.longitudOriginal);
            offsetActual += s.datosAlmacenados.length;
        }

        for (SeccionSerializada s : secciones) {
            dos.write(s.datosAlmacenados);
        }

        dos.flush();
        return baos.toByteArray();
    }

    private byte[] serializarMetadatos(DocumentoEdt doc) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        escribirStringUtf8(dos, doc.getAutor());
        escribirStringUtf8(dos, doc.getTitulo());
        dos.flush();
        return baos.toByteArray();
    }

    private byte[] serializarTexto(DocumentoEdt doc) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        escribirStringUtf8(dos, doc.getTexto());
        dos.flush();
        return baos.toByteArray();
    }

    private byte[] serializarEstilos(DocumentoEdt doc) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        List<Run> runs = doc.getRuns();
        dos.writeInt(runs.size());
        for (Run run : runs) {
            escribirRun(dos, run);
        }
        dos.flush();
        return baos.toByteArray();
    }

    private void escribirRun(DataOutputStream dos, Run run) throws IOException {
        dos.writeInt(run.getInicio());
        dos.writeInt(run.getLongitud());
        escribirStringUtf8(dos, run.getFuente());
        dos.writeShort(run.getTamano());
        dos.writeByte(run.getBanderas());
        dos.writeByte(run.getColorR());
        dos.writeByte(run.getColorG());
        dos.writeByte(run.getColorB());
        dos.writeByte(run.getResaltadoR());
        dos.writeByte(run.getResaltadoG());
        dos.writeByte(run.getResaltadoB());
    }

    private byte[] serializarParrafos(DocumentoEdt doc) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        List<Parrafo> parrafos = doc.getParrafos();
        dos.writeInt(parrafos.size());
        for (Parrafo p : parrafos) {
            dos.writeInt(p.getInicio());
            dos.writeByte(p.getAlineacion());
            dos.writeFloat(p.getInterlineado());
            dos.writeByte(p.getTipoLista());
        }
        dos.flush();
        return baos.toByteArray();
    }

    private byte[] serializarTablas(DocumentoEdt doc) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        List<TablaEdt> tablas = doc.getTablas();
        dos.writeShort(tablas.size());
        for (TablaEdt tabla : tablas) {
            dos.writeInt(tabla.getPosicion());
            dos.writeShort(tabla.getFilas());
            dos.writeShort(tabla.getColumnas());
            for (short ancho : tabla.getAnchosColumnas()) {
                dos.writeShort(ancho);
            }
            for (int f = 0; f < tabla.getFilas(); f++) {
                for (int c = 0; c < tabla.getColumnas(); c++) {
                    Celda celda = tabla.getCelda(f, c);
                    dos.writeByte(celda.getFondoR());
                    dos.writeByte(celda.getFondoG());
                    dos.writeByte(celda.getFondoB());
                    dos.writeByte(celda.getAlineacion());
                    escribirStringUtf8(dos, celda.getTexto());
                    List<Run> runs = celda.getRuns();
                    dos.writeInt(runs.size());
                    for (Run run : runs) {
                        escribirRun(dos, run);
                    }
                }
            }
        }
        dos.flush();
        return baos.toByteArray();
    }

    static void escribirStringUtf8(DataOutputStream dos, String valor) throws IOException {
        byte[] bytes = (valor != null ? valor : "").getBytes(StandardCharsets.UTF_8);
        dos.writeInt(bytes.length);
        dos.write(bytes);
    }

    static byte[] comprimirBytes(byte[] entrada) {
        Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION);
        try {
            deflater.setInput(entrada);
            deflater.finish();
            ByteArrayOutputStream baos = new ByteArrayOutputStream(Math.max(entrada.length, 32));
            byte[] buffer = new byte[4096];
            while (!deflater.finished()) {
                int escritos = deflater.deflate(buffer);
                if (escritos > 0) {
                    baos.write(buffer, 0, escritos);
                } else if (deflater.needsInput()) {
                    break;
                }
            }
            return baos.toByteArray();
        } finally {
            deflater.end();
        }
    }
}
