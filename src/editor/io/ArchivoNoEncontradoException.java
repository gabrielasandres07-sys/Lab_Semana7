package editor.io;

public class ArchivoNoEncontradoException extends EdtExcepcion {
    private final String ruta;

    public ArchivoNoEncontradoException(String ruta) {
        super("El archivo no existe o no se puede acceder: " + ruta);
        this.ruta = ruta;
    }

    public ArchivoNoEncontradoException(String ruta, Throwable causa) {
        super("El archivo no existe o no se puede acceder: " + ruta, causa);
        this.ruta = ruta;
    }

    public String getRuta() {
        return ruta;
    }
}
