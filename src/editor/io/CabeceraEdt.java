package editor.io;

import java.util.Collections;
import java.util.List;

public class CabeceraEdt {
    private final short version;
    private final byte banderas;
    private final long fechaCreacion;
    private final long fechaModificacion;
    private final short numeroSecciones;
    private final List<entradaIndice> indice;
    private final long tamanoArchivo;
    private final int crc32Almacenado;

    public CabeceraEdt(short version, byte banderas, long fechaCreacion, long fechaModificacion,
                       short numeroSecciones, List<entradaIndice> indice,
                       long tamanoArchivo, int crc32Almacenado) {
        this.version = version;
        this.banderas = banderas;
        this.fechaCreacion = fechaCreacion;
        this.fechaModificacion = fechaModificacion;
        this.numeroSecciones = numeroSecciones;
        this.indice = Collections.unmodifiableList(indice);
        this.tamanoArchivo = tamanoArchivo;
        this.crc32Almacenado = crc32Almacenado;
    }

    public short getVersion() {
        return version;
    }

    public byte getBanderas() {
        return banderas;
    }

    public boolean isComprimido() {
        return (banderas & constantesEdt.FLAG_COMPRIMIDO) != 0;
    }

    public boolean isCifrado() {
        return (banderas & constantesEdt.FLAG_CIFRADO) != 0;
    }

    public long getFechaCreacion() {
        return fechaCreacion;
    }

    public long getFechaModificacion() {
        return fechaModificacion;
    }

    public short getNumeroSecciones() {
        return numeroSecciones;
    }

    public List<entradaIndice> getIndice() {
        return indice;
    }

    public long getTamanoArchivo() {
        return tamanoArchivo;
    }

    public int getCrc32Almacenado() {
        return crc32Almacenado;
    }

    public entradaIndice buscarSeccion(byte tipo) {
        for (entradaIndice entrada : indice) {
            if (entrada.getTipo() == tipo) {
                return entrada;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return String.format(
                "CabeceraEdt{version=%d, banderas=0x%02X, comprimido=%s, secciones=%d, tamano=%d B, crc32=0x%08X}",
                version, banderas & 0xFF, isComprimido(), numeroSecciones, tamanoArchivo, crc32Almacenado);
    }
}
