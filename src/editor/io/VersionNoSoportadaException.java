package editor.io;

public class VersionNoSoportadaException extends EdtExcepcion {
    private final short versionEncontrada;

    public VersionNoSoportadaException(short versionEncontrada) {
        super("Versión de formato EDT no soportada: " + versionEncontrada
                + " (versión soportada: " + constantesEdt.VERSION_ACTUAL + ")");
        this.versionEncontrada = versionEncontrada;
    }

    public short getVersionEncontrada() {
        return versionEncontrada;
    }
}
