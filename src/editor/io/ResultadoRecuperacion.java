package editor.io;

import model.DocumentoEdt;
import java.util.Collections;
import java.util.List;

public class ResultadoRecuperacion {
    private final DocumentoEdt documento;
    private final boolean crcValido;
    private final boolean textoRecuperado;
    private final List<String> advertencias;

    public ResultadoRecuperacion(DocumentoEdt documento, boolean crcValido,
                                 boolean textoRecuperado, List<String> advertencias) {
        this.documento = documento;
        this.crcValido = crcValido;
        this.textoRecuperado = textoRecuperado;
        this.advertencias = Collections.unmodifiableList(advertencias);
    }

    public DocumentoEdt getDocumento() {
        return documento;
    }

    public boolean isCrcValido() {
        return crcValido;
    }

    public boolean isTextoRecuperado() {
        return textoRecuperado;
    }

    public List<String> getAdvertencias() {
        return advertencias;
    }
}
