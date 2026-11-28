package editor.io;

import model.DocumentoEdt;
import model.Parrafo;
import model.Run;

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

    public void escribir(DocumentoEdt documento, File archivo) throws EdtExcepcion, IOException {
        escribir(documento, archivo, documento != null && documento.isComprimido());
    }

    public void escribir(DocumentoEdt documento, File archivo, boolean comprimir) throws EdtExcepcion, IOException {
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

    public void escribir(DocumentoEdt documento, Path ruta, boolean comprimir) throws EdtExcepcion, IOException {
        if (ruta == null) {
            throw new CampoInvalidoException("La ruta de destino no puede ser nula.");
        }
        escribir(documento, ruta.toFile(), comprimir);
    }

    public byte[] escribirBytes(DocumentoEdt documento, boolean comprimir) throws EdtExcepcion {
        return escribirBytesConFecha(documento, comprimir, System.currentTimeMillis());
    }

    public byte[] escribirBytesConFecha(DocumentoEdt documento, boolean comprimir, long fechaModificacion)
            throws EdtExcepcion {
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
            List<SeccionSerializada> secciones = new ArrayList<>(4);
            secciones.add(empaquetarSeccion(constantesEdt.SECCION_METADATOS, serializarMetadatos(documento), comprimir));
            secciones.add(empaquetarSeccion(constantesEdt.SECCION_TEXTO, serializarTexto(documento), comprimir));
            secciones.add(empaquetarSeccion(constantesEdt.SECCION_ESTILOS, serializarEstilos(documento), comprimir));
            secciones.add(empaquetarSeccion(constantesEdt.SECCION_PARRAFOS, serializarParrafos(documento), comprimir));

            byte[] bloqueCrc = construirIndiceYSecciones(secciones);

            CRC32 crc32 = new CRC32();
            crc32.update(bloqueCrc);
            int valorCrc = (int) crc32.getValue();

            ByteArrayOutputStream salida = new ByteArrayOutputStream(
                    constantesEdt.TAMANO_CABECERA + bloqueCrc.length + constantesEdt.TAMANO_PIE);
            DataOutputStream dos = new DataOutputStream(salida);

            dos.write(constantesEdt.MAGIC);
            dos.writeShort(constantesEdt.VERSION_ACTUAL);
            dos.writeByte(comprimir ? constantesEdt.FLAG_COMPRIMIDO : 0);
            dos.writeLong(fechaCreacion);
            dos.writeLong(fechaModificacion);
            dos.writeShort(secciones.size());

            dos.write(bloqueCrc);
            dos.writeInt(valorCrc);
            dos.flush();
            return salida.toByteArray();
        } catch (IOException e) {
            throw new EdtExcepcion("Error interno al serializar el documento EDT.", e);
        }
    }

    private void validarExtension(String nombreArchivo) throws extensionValidaExcep {
        if (nombreArchivo == null
                || !nombreArchivo.toLowerCase().endsWith(constantesEdt.EXTENSION)) {
            throw new extensionValidaExcep(nombreArchivo);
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
        if (run.getTamano() < constantesEdt.MIN_TAMANO_FUENTE
                || run.getTamano() > constantesEdt.MAX_TAMANO_FUENTE) {
            throw new CampoInvalidoException("Tamaño de fuente fuera de rango (6..200): " + run.getTamano());
        }
        if ((run.getBanderas() & ~constantesEdt.MASCARA_ESTILOS) != 0) {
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
        if (parrafo.getAlineacion() < constantesEdt.ALINEACION_IZQUIERDA
                || parrafo.getAlineacion() > constantesEdt.ALINEACION_JUSTIFICADO) {
            throw new CampoInvalidoException("Alineación de párrafo inválida: " + parrafo.getAlineacion());
        }
        if (Float.isNaN(parrafo.getInterlineado()) || Float.isInfinite(parrafo.getInterlineado())
                || parrafo.getInterlineado() <= 0f) {
            throw new CampoInvalidoException("Interlineado inválido: " + parrafo.getInterlineado());
        }
        if (parrafo.getTipoLista() < constantesEdt.LISTA_NINGUNA
                || parrafo.getTipoLista() > constantesEdt.LISTA_NUMERADA) {
            throw new CampoInvalidoException("Tipo de lista inválido: " + parrafo.getTipoLista());
        }
    }

    private SeccionSerializada empaquetarSeccion(byte tipo, byte[] raw, boolean comprimir)
            throws CampoInvalidoException {
        if (raw.length > constantesEdt.MAX_LONGITUD_ORIGINAL) {
            throw new CampoInvalidoException("La sección " + constantesEdt.nombreSeccion(tipo)
                    + " excede el límite máximo de 64 MB (" + raw.length + " B).");
        }
        byte[] almacenados = comprimir ? comprimirBytes(raw) : raw;
        return new SeccionSerializada(tipo, almacenados, raw.length);
    }

    private byte[] construirIndiceYSecciones(List<SeccionSerializada> secciones) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);

        long offsetActual = constantesEdt.TAMANO_CABECERA
                + (long) secciones.size() * constantesEdt.TAMANO_ENTRADA_INDICE;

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
        dos.writeByte(run.getRojo());
        dos.writeByte(run.getVerde());
        dos.writeByte(run.getAzul());
        int resaltado = run.getResaltado();
        dos.writeByte((resaltado >> 16) & 0xFF);
        dos.writeByte((resaltado >> 8) & 0xFF);
        dos.writeByte(resaltado & 0xFF);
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
