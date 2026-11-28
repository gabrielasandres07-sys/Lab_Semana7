package editor.io;

public class ArchivoCorruptoException extends EdtExcepcion {
    private final int crcEsperado;
    private final int crcCalculado;

    public ArchivoCorruptoException(int crcEsperado, int crcCalculado) {
        super(String.format(
                "Archivo corrupto: CRC32 no coincide (almacenado=0x%08X, calculado=0x%08X). "
                        + "Puede intentar una recuperación parcial.",
                crcEsperado, crcCalculado));
        this.crcEsperado = crcEsperado;
        this.crcCalculado = crcCalculado;
    }

    public ArchivoCorruptoException(String detalle, Throwable causa) {
        super("Archivo corrupto: " + detalle, causa);
        this.crcEsperado = 0;
        this.crcCalculado = 0;
    }

    public int getCrcEsperado() {
        return crcEsperado;
    }

    public int getCrcCalculado() {
        return crcCalculado;
    }
}
