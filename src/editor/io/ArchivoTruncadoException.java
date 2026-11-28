package editor.io;

public class ArchivoTruncadoException extends EdtExcepcion {
    public ArchivoTruncadoException(String detalle) {
        super("Archivo incompleto: " + detalle);
    }

    public ArchivoTruncadoException(String detalle, Throwable causa) {
        super("Archivo incompleto: " + detalle, causa);
    }
}
