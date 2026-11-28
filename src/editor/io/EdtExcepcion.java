package editor.io;

public class EdtExcepcion extends Exception {
    public EdtExcepcion(String mensaje) {
        super(mensaje);
    }

    public EdtExcepcion(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
