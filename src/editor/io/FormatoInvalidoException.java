package editor.io;

public class FormatoInvalidoException extends EdtExcepcion {
    public FormatoInvalidoException(String detalle) {
        super("No es un archivo EDT: " + detalle);
    }
}
