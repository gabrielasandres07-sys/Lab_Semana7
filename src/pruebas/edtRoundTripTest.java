package pruebas;

import editor.io.*;
import model.DocumentoEdt;
import model.Parrafo;
import model.Run;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.platform.console.ConsoleLauncher;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class edtRoundTripTest {

    private final edtWriter writer = new edtWriter();
    private final edtReader reader = new edtReader();

    @TempDir
    Path tempDir;

    public static void main(String[] args) {
        ConsoleLauncher.main(new String[]{
                "execute", "--select-class", edtRoundTripTest.class.getName(), "--details=tree"
        });
    }

    @Test
    @DisplayName("Ida y vuelta sin compresión: bytes idénticos salvo los 8 bytes de fecha de modificación")
    void idaYVueltaSinCompresion() throws Exception {
        verificarIdaYVueltaExacta(GeneradorMuestras.crearDocumentoMuestra(), false);
    }

    @Test
    @DisplayName("Ida y vuelta con compresión: bytes idénticos salvo los 8 bytes de fecha de modificación")
    void idaYVueltaConCompresion() throws Exception {
        verificarIdaYVueltaExacta(GeneradorMuestras.crearDocumentoMuestra(), true);
    }

    @Test
    @DisplayName("Documento vacío (sin comprimir y comprimido)")
    void documentoVacio() throws Exception {
        DocumentoEdt vacio = new DocumentoEdt();
        vacio.setAutor("");
        vacio.setTitulo("");
        vacio.setTexto("");

        for (boolean comprimir : new boolean[]{false, true}) {
            byte[] bytes = writer.escribirBytes(vacio, comprimir);
            DocumentoEdt leido = reader.leer(bytes);
            assertTrue(vacio.mismoContenido(leido));
            assertEquals("", leido.getTexto());
            assertTrue(leido.getRuns().isEmpty());
            assertTrue(leido.getParrafos().isEmpty());
        }
    }

    @Test
    @DisplayName("Caracteres especiales: tildes, ñ, Ñ y emojis (pares sustitutos UTF-16 vs UTF-8)")
    void caracteresEspecialesYUnicode() throws Exception {
        DocumentoEdt doc = new DocumentoEdt();
        doc.setAutor("José Núñez \uD83D\uDE80");
        doc.setTitulo("Canción del pingüino \uD83D\uDC27");
        String texto = "ÁÉÍÓÚ áéíóú Ññ Üü — Emojis: \uD83D\uDE00\uD83D\uDCC4\u2705 Fin.";
        doc.setTexto(texto);
        int inicioEmoji = texto.indexOf("\uD83D\uDE00");
        doc.agregarRun(new Run(inicioEmoji, 5, "Segoe UI Emoji", 16, Run.NEGRITA, 0x0A141E));

        for (boolean comprimir : new boolean[]{false, true}) {
            byte[] bytes = writer.escribirBytes(doc, comprimir);
            DocumentoEdt leido = reader.leer(bytes);
            assertTrue(doc.mismoContenido(leido));
            assertEquals(texto, leido.getTexto());
            assertEquals(doc.getAutor(), leido.getAutor());
            assertEquals(doc.getTitulo(), leido.getTitulo());
        }
    }

    @Test
    @DisplayName("Las 16 combinaciones de banderas de estilo (0x00 a 0x0F)")
    void las16CombinacionesDeEstilos() throws Exception {
        DocumentoEdt doc = new DocumentoEdt();
        doc.setTexto("0123456789ABCDEF");
        for (int mask = 0; mask < 16; mask++) {
            int color = ((mask * 15) << 16) | (((15 - mask) * 15) << 8) | 128;
            doc.agregarRun(new Run(mask, 1, "Arial", 10 + mask, mask, color));
        }

        byte[] bytes = writer.escribirBytes(doc, true);
        DocumentoEdt leido = reader.leer(bytes);

        assertEquals(16, leido.getRuns().size());
        for (int mask = 0; mask < 16; mask++) {
            Run r = leido.getRuns().get(mask);
            assertEquals(mask, r.getBanderas());
            assertEquals((mask & 1) != 0, r.isNegrita());
            assertEquals((mask & 2) != 0, r.isCursiva());
            assertEquals((mask & 4) != 0, r.isSubrayado());
            assertEquals((mask & 8) != 0, r.isTachado());
        }
    }

    @Test
    @DisplayName("Párrafos con todas las alineaciones, interlineados y tipos de lista")
    void parrafosCompletos() throws Exception {
        DocumentoEdt doc = new DocumentoEdt();
        doc.setTexto("Uno\nDos\nTres\nCuatro");
        doc.agregarParrafo(new Parrafo(0, Parrafo.IZQUIERDA, 1.0f, Parrafo.SIN_LISTA));
        doc.agregarParrafo(new Parrafo(4, Parrafo.CENTRO, 1.15f, Parrafo.VINETA));
        doc.agregarParrafo(new Parrafo(8, Parrafo.DERECHA, 1.5f, Parrafo.NUMERADA));
        doc.agregarParrafo(new Parrafo(13, Parrafo.JUSTIFICADO, 2.0f, Parrafo.SIN_LISTA));

        byte[] bytes = writer.escribirBytes(doc, true);
        DocumentoEdt leido = reader.leer(bytes);

        assertTrue(doc.mismoContenido(leido));
        assertEquals(4, leido.getParrafos().size());
    }

    @Test
    @DisplayName("Lectura de cabecera con RandomAccessFile y metadatos rápidos sobre muestras oficiales")
    void lecturaCabeceraYMetadatosConRandomAccessFile() throws Exception {
        Path ej1 = Path.of("muestras", "ejemplo1.edt");
        Path ej2 = Path.of("muestras", "ejemplo2.edt");
        assertTrue(Files.exists(ej1));
        assertTrue(Files.exists(ej2));

        CabeceraEdt cab1 = reader.leerCabecera(ej1);
        CabeceraEdt cab2 = reader.leerCabecera(ej2);

        assertEquals(constantesEdt.VERSION_ACTUAL, cab1.getVersion());
        assertFalse(cab1.isComprimido());
        assertTrue(cab2.isComprimido());
        assertEquals(4, cab1.getNumeroSecciones());
        assertEquals(4, cab2.getNumeroSecciones());
        assertTrue(cab2.getTamanoArchivo() < cab1.getTamanoArchivo());

        DocumentoEdt meta1 = reader.leerMetadatosRapido(ej1);
        DocumentoEdt meta2 = reader.leerMetadatosRapido(ej2);
        assertEquals("Equipo EDT - Integrante B", meta1.getAutor());
        assertEquals(meta1.getAutor(), meta2.getAutor());
        assertEquals(meta1.getTitulo(), meta2.getTitulo());
    }

    private void verificarIdaYVueltaExacta(DocumentoEdt original, boolean comprimir) throws Exception {
        Path archivo1 = tempDir.resolve(comprimir ? "rt_comp_1.edt" : "rt_plain_1.edt");
        Path archivo2 = tempDir.resolve(comprimir ? "rt_comp_2.edt" : "rt_plain_2.edt");

        writer.escribir(original, archivo1, comprimir);
        DocumentoEdt leido = reader.leer(archivo1);
        assertTrue(original.mismoContenido(leido));

        Thread.sleep(15);
        writer.escribir(leido, archivo2, comprimir);

        byte[] b1 = Files.readAllBytes(archivo1);
        byte[] b2 = Files.readAllBytes(archivo2);

        assertEquals(b1.length, b2.length);
        assertArrayEquals(
                Arrays.copyOfRange(b1, 0, constantesEdt.OFFSET_FECHA_MODIFICACION),
                Arrays.copyOfRange(b2, 0, constantesEdt.OFFSET_FECHA_MODIFICACION));
        assertFalse(Arrays.equals(
                Arrays.copyOfRange(b1, constantesEdt.OFFSET_FECHA_MODIFICACION, constantesEdt.OFFSET_FECHA_MODIFICACION + 8),
                Arrays.copyOfRange(b2, constantesEdt.OFFSET_FECHA_MODIFICACION, constantesEdt.OFFSET_FECHA_MODIFICACION + 8)));
        assertArrayEquals(
                Arrays.copyOfRange(b1, constantesEdt.OFFSET_FECHA_MODIFICACION + 8, b1.length),
                Arrays.copyOfRange(b2, constantesEdt.OFFSET_FECHA_MODIFICACION + 8, b2.length));
    }
}
