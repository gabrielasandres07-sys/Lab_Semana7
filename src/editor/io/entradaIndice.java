package editor.io;

public class entradaIndice {
    private final byte tipo;
    private final long offset;
    private final int longitudAlmacenada;
    private final int longitudOriginal;

    public entradaIndice(byte tipo, long offset, int longitudAlmacenada, int longitudOriginal) {
        this.tipo = tipo;
        this.offset = offset;
        this.longitudAlmacenada = longitudAlmacenada;
        this.longitudOriginal = longitudOriginal;
    }

    public byte getTipo() {
        return tipo;
    }

    public String getNombreSeccion() {
        return constantesEdt.nombreSeccion(tipo);
    }

    public long getOffset() {
        return offset;
    }

    public long getOffsetFinExclusivo() {
        return offset + longitudAlmacenada;
    }

    public int getLongitudAlmacenada() {
        return longitudAlmacenada;
    }

    public int getLongitudOriginal() {
        return longitudOriginal;
    }

    @Override
    public String toString() {
        return String.format(
                "entradaIndice{tipo=%d (%s), offset=%d, almacenada=%d B, original=%d B}",
                tipo & 0xFF, getNombreSeccion(), offset, longitudAlmacenada, longitudOriginal);
    }
}
