package editor.io;

public final class constantesEdt {

    private constantesEdt() {

    }

    public static final String EXTENSION = ".edt";

    public static final byte[] MAGIC = {0x45, 0x44, 0x54, 0x00};

    public static final short VERSION_ACTUAL = 1;

    public static final int TAMANO_CABECERA = 25;

    public static final int TAMANO_ENTRADA_INDICE = 17;

    public static final int TAMANO_PIE = 4;

    public static final int TAMANO_MINIMO_ARCHIVO = TAMANO_CABECERA + TAMANO_ENTRADA_INDICE + TAMANO_PIE;

    public static final int OFFSET_FECHA_CREACION = 7;

    public static final int OFFSET_FECHA_MODIFICACION = 15;

    public static final int OFFSET_INDICE = TAMANO_CABECERA;

    public static final byte FLAG_COMPRIMIDO = 0x01;

    public static final byte FLAG_CIFRADO = 0x02;

    public static final int MASCARA_BANDERAS_CABECERA = FLAG_COMPRIMIDO | FLAG_CIFRADO;

    public static final byte ESTILO_NEGRITA = 0x01;

    public static final byte ESTILO_CURSIVA = 0x02;

    public static final byte ESTILO_SUBRAYADO = 0x04;

    public static final byte ESTILO_TACHADO = 0x08;

    public static final int MASCARA_ESTILOS = ESTILO_NEGRITA | ESTILO_CURSIVA | ESTILO_SUBRAYADO | ESTILO_TACHADO;

    public static final byte SECCION_METADATOS = 1;
    public static final byte SECCION_TEXTO = 2;
    public static final byte SECCION_ESTILOS = 3;
    public static final byte SECCION_PARRAFOS = 4;
    public static final byte SECCION_TABLAS = 5;
    public static final byte SECCION_IMAGENES = 6;

    public static final byte ALINEACION_IZQUIERDA = 0;
    public static final byte ALINEACION_CENTRO = 1;
    public static final byte ALINEACION_DERECHA = 2;
    public static final byte ALINEACION_JUSTIFICADO = 3;

    public static final byte LISTA_NINGUNA = 0;
    public static final byte LISTA_VINETA = 1;
    public static final byte LISTA_NUMERADA = 2;

    public static final char MARCADOR_TABLA = '\uFFFC';

    // --- Límites de validación (Sección 4.6) ---
    public static final int MIN_SECCIONES = 1;
    public static final int MAX_SECCIONES = 16;

    public static final int MAX_LONGITUD_ORIGINAL = 64 * 1024 * 1024;

    public static final int MIN_TAMANO_FUENTE = 6;
    public static final int MAX_TAMANO_FUENTE = 200;

    public static final int MIN_FILAS = 1;
    public static final int MAX_FILAS = 50;

    public static final int MIN_COLUMNAS = 1;
    public static final int MAX_COLUMNAS = 20;

    public static final int MIN_BYTES_RUN = 21;

    public static final int BYTES_PARRAFO = 10;

    public static final int MIN_BYTES_TABLA = 22;

    public static final int MIN_BYTES_CELDA = 12;

    public static String nombreSeccion(byte tipo) {
        return switch (tipo) {
            case SECCION_METADATOS ->
                "Metadatos";
            case SECCION_TEXTO ->
                "Texto";
            case SECCION_ESTILOS ->
                "Estilos";
            case SECCION_PARRAFOS ->
                "Párrafos";
            case SECCION_TABLAS ->
                "Tablas";
            case SECCION_IMAGENES ->
                "Imágenes";
            default ->
                "Desconocida (" + (tipo & 0xFF) + ")";
        };
    }

    public static boolean esTipoSeccionValido(byte tipo) {
        return tipo >= SECCION_METADATOS && tipo <= SECCION_IMAGENES;
    }
}
