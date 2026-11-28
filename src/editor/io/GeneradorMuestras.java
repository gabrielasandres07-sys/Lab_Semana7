package editor.io;

import model.DocumentoEdt;
import model.Parrafo;
import model.Run;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

public class GeneradorMuestras {

    public static DocumentoEdt crearDocumentoMuestra() {
        DocumentoEdt doc = new DocumentoEdt();
        doc.setAutor("Equipo EDT - Integrante B");
        doc.setTitulo("Especificación y Demostración del Formato Binario .edt");
        long fechaBase = 1764336000000L;
        doc.setFechaCreacion(fechaBase);
        doc.setFechaModificacion(fechaBase);

        String p1 = "Informe Técnico: Formato Binario .edt v1\n";
        String p2 = "Este documento demuestra el almacenamiento binario en big-endian con cabecera de 25 bytes, "
                + "índice de acceso aleatorio, secciones independientes y verificación de integridad CRC32. "
                + "Soporta acentos (áéíóú), eñes (ñÑ) y emojis (\uD83D\uDCC4\u2705).\n";
        String p3 = "Características principales del formato binario propio:\n";
        String p4 = "Cabecera fija con número mágico EDT\\0, versión, banderas y marcas de tiempo.\n";
        String p5 = "Índice de 17 bytes por sección que permite seek() directo con RandomAccessFile.\n";
        String p6 = "Compresión por sección usando Deflater/Inflater sin depender de librerías externas.\n";
        String p7 = "Nota final: al volver a guardar un documento sin modificar su contenido, el archivo resultante "
                + "es idéntico byte por byte excepto los 8 bytes de la fecha de modificación.";

        String textoCompleto = p1 + p2 + p3 + p4 + p5 + p6 + p7;
        doc.setTexto(textoCompleto);

        int o1 = 0;
        int o2 = o1 + p1.length();
        int o3 = o2 + p2.length();
        int o4 = o3 + p3.length();
        int o5 = o4 + p4.length();
        int o6 = o5 + p5.length();
        int o7 = o6 + p6.length();

        doc.agregarRun(new Run(o1, p1.length() - 1, "Georgia", 20,
                Run.NEGRITA | Run.SUBRAYADO, 0x143C8C, 0xF0F5FF));
        doc.agregarRun(new Run(o2, p2.length() - 1, "Arial", 12,
                0, 0x212121));
        doc.agregarRun(new Run(o3, p3.length() - 1, "Arial", 14,
                Run.NEGRITA, 0x00643C));
        doc.agregarRun(new Run(o4, p4.length() - 1, "Calibri", 11,
                Run.CURSIVA, 0x323232));
        doc.agregarRun(new Run(o5, p5.length() - 1, "Calibri", 11,
                Run.NEGRITA, 0x323232));
        doc.agregarRun(new Run(o6, p6.length() - 1, "Calibri", 11,
                Run.TACHADO, 0x782828));
        doc.agregarRun(new Run(o7, p7.length(), "Consolas", 10,
                Run.CURSIVA, 0x505050, 0xFFFACD));

        doc.agregarParrafo(new Parrafo(o1, Parrafo.CENTRO, 1.5f, Parrafo.SIN_LISTA));
        doc.agregarParrafo(new Parrafo(o2, Parrafo.JUSTIFICADO, 1.15f, Parrafo.SIN_LISTA));
        doc.agregarParrafo(new Parrafo(o3, Parrafo.IZQUIERDA, 1.2f, Parrafo.SIN_LISTA));
        doc.agregarParrafo(new Parrafo(o4, Parrafo.IZQUIERDA, 1.15f, Parrafo.VINETA));
        doc.agregarParrafo(new Parrafo(o5, Parrafo.IZQUIERDA, 1.15f, Parrafo.VINETA));
        doc.agregarParrafo(new Parrafo(o6, Parrafo.IZQUIERDA, 1.15f, Parrafo.VINETA));
        doc.agregarParrafo(new Parrafo(o7, Parrafo.DERECHA, 1.0f, Parrafo.SIN_LISTA));

        return doc;
    }

    public static void main(String[] args) throws Exception {
        Path baseMuestras = args.length > 0 ? Path.of(args[0]) : Path.of("muestras");
        Path dirDanados = baseMuestras.resolve("dañados");
        Files.createDirectories(dirDanados);

        edtWriter writer = new edtWriter();
        edtReader reader = new edtReader();

        DocumentoEdt doc = crearDocumentoMuestra();
        long fechaFija = doc.getFechaModificacion();

        Path ejemplo1 = baseMuestras.resolve("ejemplo1.edt");
        byte[] bytesSinComprimir = writer.escribirBytesConFecha(doc, false, fechaFija);
        Files.write(ejemplo1, bytesSinComprimir);

        Path ejemplo2 = baseMuestras.resolve("ejemplo2.edt");
        byte[] bytesComprimidos = writer.escribirBytesConFecha(doc, true, fechaFija);
        Files.write(ejemplo2, bytesComprimidos);

        Path truncado = dirDanados.resolve("truncado.edt");
        Files.write(truncado, Arrays.copyOf(bytesSinComprimir, bytesSinComprimir.length / 2));

        CabeceraEdt cab1 = reader.leerCabecera(ejemplo1);
        byte[] bytesAlterados = Arrays.copyOf(bytesSinComprimir, bytesSinComprimir.length);
        entradaIndice secEstilos = cab1.buscarSeccion(constantesEdt.SECCION_ESTILOS);
        int posAlterar = (int) (secEstilos.getOffset() + Math.min(10, secEstilos.getLongitudAlmacenada() - 1));
        bytesAlterados[posAlterar] ^= 0xFF;
        Path byteAlterado = dirDanados.resolve("byte_alterado.edt");
        Files.write(byteAlterado, bytesAlterados);

        Path extCambiada = dirDanados.resolve("extension_cambiada.txt");
        Files.write(extCambiada, bytesSinComprimir);

        CabeceraEdt cab2 = reader.leerCabecera(ejemplo2);

        System.out.println("=== MUESTRAS GENERADAS ===");
        System.out.printf("ejemplo1.edt (sin comprimir): %d bytes | CRC32=0x%08X%n",
                bytesSinComprimir.length, cab1.getCrc32Almacenado());
        System.out.printf("ejemplo2.edt (comprimido)   : %d bytes | CRC32=0x%08X%n",
                bytesComprimidos.length, cab2.getCrc32Almacenado());
        double ahorro = (1.0 - (double) bytesComprimidos.length / bytesSinComprimir.length) * 100.0;
        System.out.printf("Ahorro total con compresión : %d bytes (%.2f%%)%n",
                bytesSinComprimir.length - bytesComprimidos.length, ahorro);
        System.out.printf("truncado.edt                : %d bytes%n", Files.size(truncado));
        System.out.printf("byte_alterado.edt           : %d bytes (byte alterado en offset %d)%n",
                Files.size(byteAlterado), posAlterar);
        System.out.printf("extension_cambiada.txt      : %d bytes%n", Files.size(extCambiada));

        System.out.println("\n=== OFFSETS REALES DE ejemplo1.edt (sin comprimir) ===");
        System.out.printf("Cabecera : 0 - 24 (25 B)%n");
        System.out.printf("Índice   : 25 - %d (%d B = %d × 17 B)%n",
                25 + cab1.getNumeroSecciones() * 17 - 1,
                cab1.getNumeroSecciones() * 17,
                cab1.getNumeroSecciones());
        for (entradaIndice e : cab1.getIndice()) {
            System.out.printf("Sección %d (%-9s): %4d - %4d (%4d B almacenados, %4d B originales)%n",
                    e.getTipo(), e.getNombreSeccion(), e.getOffset(),
                    e.getOffsetFinExclusivo() - 1, e.getLongitudAlmacenada(), e.getLongitudOriginal());
        }
        System.out.printf("Pie CRC32: %4d - %4d (4 B) -> 0x%08X%n",
                bytesSinComprimir.length - 4, bytesSinComprimir.length - 1, cab1.getCrc32Almacenado());

        DocumentoEdt leido1 = reader.leer(new File(ejemplo1.toString()));
        DocumentoEdt leido2 = reader.leer(new File(ejemplo2.toString()));
        doc.setComprimido(false);
        boolean ok1 = leido1.mismoContenido(doc);
        doc.setComprimido(true);
        boolean ok2 = leido2.mismoContenido(doc);
        if (!ok1 || !ok2) {
            throw new IllegalStateException("Error de verificación: los documentos leídos no coinciden con el original.");
        }
        System.out.println("\nVerificación OK: ejemplo1.edt y ejemplo2.edt se deserializan idénticamente al modelo original.");
    }
}
