package pruebas;

import editor.io.*;
import model.DocumentoEdt;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.console.ConsoleLauncher;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.*;

public class edtErrores {

    private final edtWriter writer = new edtWriter();
    private final edtReader reader = new edtReader();

    @TempDir
    Path tempDir;

    public static void main(String[] args) {
        ConsoleLauncher.main(new String[]{
                "execute", "--select-class", edtErrores.class.getName(), "--details=tree"
        });
    }

    @Test
    @DisplayName("ArchivoNoEncontradoException cuando el archivo no existe")
    void archivoNoEncontrado() {
        Path inexistente = tempDir.resolve("no_existe.edt");
        ArchivoNoEncontradoException ex = assertThrows(
                ArchivoNoEncontradoException.class,
                () -> reader.leer(inexistente));
        assertInstanceOf(EdtExcepcion.class, ex);
        assertTrue(ex.getMessage().contains("no existe"));
    }

    @Test
    @DisplayName("extensionValidaExcep con archivo de extensión distinta a .edt")
    void extensionInvalida() {
        Path archivoTxt = Path.of("muestras", "dañados", "extension_cambiada.txt");
        assertTrue(Files.exists(archivoTxt), "Debe existir muestras/dañados/extension_cambiada.txt");

        extensionValidaExcep ex = assertThrows(
                extensionValidaExcep.class,
                () -> reader.leer(archivoTxt));
        assertInstanceOf(EdtExcepcion.class, ex);
        assertEquals("extension_cambiada.txt", ex.getNombreArchivo());
    }

    @Test
    @DisplayName("FormatoInvalidoException cuando el magic no es EDT\\0 aunque tenga extensión .edt")
    void formatoInvalidoMagicIncorrecto() throws Exception {
        Path falso = tempDir.resolve("falso.edt");
        Files.write(falso, "Esto NO es un archivo binario EDT válido".getBytes(StandardCharsets.UTF_8));

        FormatoInvalidoException ex = assertThrows(
                FormatoInvalidoException.class,
                () -> reader.leer(falso));
        assertInstanceOf(EdtExcepcion.class, ex);
        assertTrue(ex.getMessage().contains("No es un archivo EDT"));
    }

    @Test
    @DisplayName("VersionNoSoportadaException cuando la versión en cabecera no es 1")
    void versionNoSoportada() throws Exception {
        byte[] valido = crearBytesValidos(false);
        valido[4] = 0x00;
        valido[5] = 99;

        VersionNoSoportadaException ex = assertThrows(
                VersionNoSoportadaException.class,
                () -> reader.leer(valido));
        assertInstanceOf(EdtExcepcion.class, ex);
        assertEquals(99, ex.getVersionEncontrada());
        assertTrue(ex.getMessage().contains("99"));
    }

    @Test
    @DisplayName("ArchivoTruncadoException con muestra dañados/truncado.edt")
    void archivoTruncadoMuestra() {
        Path truncado = Path.of("muestras", "dañados", "truncado.edt");
        assertTrue(Files.exists(truncado), "Debe existir muestras/dañados/truncado.edt");

        ArchivoTruncadoException ex = assertThrows(
                ArchivoTruncadoException.class,
                () -> reader.leer(truncado));
        assertInstanceOf(EdtExcepcion.class, ex);
        assertTrue(ex.getMessage().contains("Archivo incompleto"));
    }

    @Test
    @DisplayName("ArchivoCorruptoException con muestra dañados/byte_alterado.edt y recuperación parcial")
    void archivoCorruptoYRecuperacionParcial() throws Exception {
        Path alterado = Path.of("muestras", "dañados", "byte_alterado.edt");
        assertTrue(Files.exists(alterado), "Debe existir muestras/dañados/byte_alterado.edt");

        ArchivoCorruptoException ex = assertThrows(
                ArchivoCorruptoException.class,
                () -> reader.leer(alterado));
        assertInstanceOf(EdtExcepcion.class, ex);
        assertNotEquals(ex.getCrcEsperado(), ex.getCrcCalculado());

        ResultadoRecuperacion recuperacion = reader.recuperarParcial(alterado);
        assertFalse(recuperacion.isCrcValido());
        assertTrue(recuperacion.isTextoRecuperado());
        assertFalse(recuperacion.getAdvertencias().isEmpty());
        assertFalse(recuperacion.getDocumento().getTexto().isEmpty());
        assertEquals("Equipo EDT - Integrante B", recuperacion.getDocumento().getAutor());
    }

    @Test
    @DisplayName("CampoInvalidoException con número de secciones fuera de rango (1..16)")
    void campoInvalidoNumeroSecciones() throws Exception {
        byte[] datos = crearBytesValidos(false);
        datos[23] = 0x00;
        datos[24] = 25;

        CampoInvalidoException ex = assertThrows(
                CampoInvalidoException.class,
                () -> reader.leer(datos));
        assertInstanceOf(EdtExcepcion.class, ex);
    }

    @Test
    @DisplayName("Archivo de solo 2 bytes lanza ArchivoTruncadoException sin fallar")
    void archivoDemasiadoCorto() {
        assertThrows(ArchivoTruncadoException.class, () -> reader.leer(new byte[]{0x45, 0x44}));
    }

    @Test
    @DisplayName("Entradas nulas nunca lanzan NullPointerException")
    void entradasNulasNoLanzanNpe() {
        assertThrows(CampoInvalidoException.class, () -> reader.leer((byte[]) null));
        assertThrows(ArchivoNoEncontradoException.class, () -> reader.leer((Path) null));
        assertThrows(CampoInvalidoException.class, () -> writer.escribirBytes(null, false));
    }

    @Test
    @DisplayName("Banderas de cabecera con bits no definidos lanzan CampoInvalidoException")
    void banderasCabeceraIndefinidas() throws Exception {
        byte[] datos = crearBytesValidos(false);
        datos[6] = (byte) 0x80;
        assertThrows(CampoInvalidoException.class, () -> reader.leer(datos));
    }

    @Test
    @DisplayName("Longitud original absurda (> 64 MB) se rechaza sin OutOfMemoryError")
    void longitudOriginalAbsurdaNoCausaOom() throws Exception {
        byte[] datos = crearBytesValidos(true);
        escribirIntBigEndian(datos, 38, Integer.MAX_VALUE);
        recalcularCrc(datos);

        assertThrows(CampoInvalidoException.class, () -> reader.leer(datos));
    }

    @Test
    @DisplayName("Cantidad absurda de runs en Estilos se rechaza sin OutOfMemoryError")
    void cantidadAbsurdaDeRunsNoCausaOom() throws Exception {
        byte[] seccionEstilosMaliciosa = new byte[4];
        escribirIntBigEndian(seccionEstilosMaliciosa, 0, 500_000_000);

        byte[] archivo = construirArchivoUnicaSeccion(constantesEdt.SECCION_ESTILOS, seccionEstilosMaliciosa);
        assertThrows(CampoInvalidoException.class, () -> reader.leer(archivo));
    }

    @Test
    @DisplayName("Longitud de cadena negativa se rechaza sin NegativeArraySizeException")
    void longitudCadenaNegativaNoLanzaNegativeArraySize() throws Exception {
        byte[] seccionTextoMaliciosa = new byte[4];
        escribirIntBigEndian(seccionTextoMaliciosa, 0, -100);

        byte[] archivo = construirArchivoUnicaSeccion(constantesEdt.SECCION_TEXTO, seccionTextoMaliciosa);
        assertThrows(CampoInvalidoException.class, () -> reader.leer(archivo));
    }

    @Test
    @DisplayName("Tamaño de fuente fuera de rango (6..200) y banderas de estilo indefinidas lanzan CampoInvalidoException")
    void estiloFuenteYBanderasInvalidas() throws Exception {
        byte[] estilosMalTamano = construirSeccionEstilosConRun(0, 0, "Arial", (short) 3, (byte) 0x01);
        byte[] archA = construirArchivoUnicaSeccion(constantesEdt.SECCION_ESTILOS, estilosMalTamano);
        assertThrows(CampoInvalidoException.class, () -> reader.leer(archA));

        byte[] estilosMalFlags = construirSeccionEstilosConRun(0, 0, "Arial", (short) 12, (byte) 0x20);
        byte[] archB = construirArchivoUnicaSeccion(constantesEdt.SECCION_ESTILOS, estilosMalFlags);
        assertThrows(CampoInvalidoException.class, () -> reader.leer(archB));
    }

    @Test
    @DisplayName("Run cuyo rango excede la longitud del texto lanza CampoInvalidoException")
    void runFueraDeLimitesDeTexto() throws Exception {
        byte[] estilosFueraRango = construirSeccionEstilosConRun(0, 50, "Arial", (short) 12, (byte) 0x01);
        byte[] archivo = construirArchivoUnicaSeccion(constantesEdt.SECCION_ESTILOS, estilosFueraRango);
        assertThrows(CampoInvalidoException.class, () -> reader.leer(archivo));
    }

    @Test
    @DisplayName("Párrafo con alineación o interlineado inválido lanza CampoInvalidoException")
    void parrafoInvalido() throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        dos.writeInt(1);
        dos.writeInt(0);
        dos.writeByte(9);
        dos.writeFloat(1.0f);
        dos.writeByte(0);
        dos.flush();

        byte[] archivo = construirArchivoUnicaSeccion(constantesEdt.SECCION_PARRAFOS, baos.toByteArray());
        assertThrows(CampoInvalidoException.class, () -> reader.leer(archivo));
    }

    @Test
    @DisplayName("Offset del índice que excede el tamaño del archivo lanza ArchivoTruncadoException")
    void indiceExcedeTamanoArchivo() throws Exception {
        byte[] datos = crearBytesValidos(false);
        long offsetInvalido = datos.length + 500L;
        for (int i = 0; i < 8; i++) {
            datos[26 + i] = (byte) (offsetInvalido >>> (56 - 8 * i));
        }
        recalcularCrc(datos);

        assertThrows(ArchivoTruncadoException.class, () -> reader.leer(datos));
    }

    @Test
    @DisplayName("edtWriter rechaza guardar en un archivo con extensión distinta a .edt")
    void escritorRechazaExtensionInvalida() {
        DocumentoEdt doc = new DocumentoEdt();
        Path destino = tempDir.resolve("documento.docx");
        assertThrows(extensionValidaExcep.class, () -> writer.escribir(doc, destino, false));
    }

    @Test
    @DisplayName("leerCabecera con RandomAccessFile detecta truncado y magic inválido")
    void leerCabeceraDetectaErrores() throws Exception {
        Path truncado = Path.of("muestras", "dañados", "truncado.edt");
        assertThrows(ArchivoTruncadoException.class, () -> reader.leerCabecera(truncado));

        Path falso = tempDir.resolve("bad_magic.edt");
        Files.write(falso, new byte[]{1, 2, 3, 4, 5, 6, 7, 8});
        assertThrows(FormatoInvalidoException.class, () -> reader.leerCabecera(falso));
    }

    private byte[] crearBytesValidos(boolean comprimir) throws EdtExcepcion {
        DocumentoEdt doc = GeneradorMuestras.crearDocumentoMuestra();
        return writer.escribirBytesConFecha(doc, comprimir, 1764336000000L);
    }

    private byte[] construirSeccionEstilosConRun(int inicio, int longitud, String fuente,
                                                 short tamano, byte banderas) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(baos);
        dos.writeInt(1);
        dos.writeInt(inicio);
        dos.writeInt(longitud);
        byte[] fuenteBytes = fuente.getBytes(StandardCharsets.UTF_8);
        dos.writeInt(fuenteBytes.length);
        dos.write(fuenteBytes);
        dos.writeShort(tamano);
        dos.writeByte(banderas);
        dos.writeByte(0);
        dos.writeByte(0);
        dos.writeByte(0);
        dos.writeByte(255);
        dos.writeByte(255);
        dos.writeByte(255);
        dos.flush();
        return baos.toByteArray();
    }

    private byte[] construirArchivoUnicaSeccion(byte tipoSeccion, byte[] payload) throws Exception {
        ByteArrayOutputStream bloqueCrc = new ByteArrayOutputStream();
        DataOutputStream dosBloque = new DataOutputStream(bloqueCrc);
        long offset = constantesEdt.TAMANO_CABECERA + constantesEdt.TAMANO_ENTRADA_INDICE;
        dosBloque.writeByte(tipoSeccion);
        dosBloque.writeLong(offset);
        dosBloque.writeInt(payload.length);
        dosBloque.writeInt(payload.length);
        dosBloque.write(payload);
        dosBloque.flush();
        byte[] bytesBloque = bloqueCrc.toByteArray();

        CRC32 crc32 = new CRC32();
        crc32.update(bytesBloque);

        ByteArrayOutputStream total = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(total);
        dos.write(constantesEdt.MAGIC);
        dos.writeShort(constantesEdt.VERSION_ACTUAL);
        dos.writeByte(0);
        dos.writeLong(1000L);
        dos.writeLong(1000L);
        dos.writeShort(1);
        dos.write(bytesBloque);
        dos.writeInt((int) crc32.getValue());
        dos.flush();
        return total.toByteArray();
    }

    private void escribirIntBigEndian(byte[] buf, int offset, int valor) {
        buf[offset] = (byte) (valor >>> 24);
        buf[offset + 1] = (byte) (valor >>> 16);
        buf[offset + 2] = (byte) (valor >>> 8);
        buf[offset + 3] = (byte) valor;
    }

    private void recalcularCrc(byte[] datos) {
        CRC32 crc = new CRC32();
        crc.update(datos, constantesEdt.OFFSET_INDICE,
                datos.length - constantesEdt.TAMANO_CABECERA - constantesEdt.TAMANO_PIE);
        escribirIntBigEndian(datos, datos.length - 4, (int) crc.getValue());
    }
}
