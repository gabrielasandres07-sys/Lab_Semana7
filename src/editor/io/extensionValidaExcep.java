package editor.io;

public class extensionValidaExcep extends EdtExcepcion {
    private final String nombreArchivo;

    public extensionValidaExcep(String nombreArchivo) {
        super("Extensión inválida para archivo EDT: '" + nombreArchivo
                + "'. Se esperaba la extensión " + constantesEdt.EXTENSION);
        this.nombreArchivo = nombreArchivo;
    }

    public String getNombreArchivo() {
        return nombreArchivo;
    }
}
