package editor.io;

public class CampoInvalidoException extends EdtExcepcion {
    public CampoInvalidoException(String detalle) {
        super("Campo inválido en archivo EDT: " + detalle);
    }
}
