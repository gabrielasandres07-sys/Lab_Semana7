/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ui;

/**
 *
 * @author USER
 */

import java.awt.Color;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.List;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.Element;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyleContext;
import javax.swing.text.StyledDocument;
import model.DocumentoEdt;
import model.Parrafo;
import model.Run;


public class AdaptadorDocumento {

    public static final String FUENTE_PREDETERMINADA = elegirFuentePredeterminada();
    public static final int TAMANO_PREDETERMINADO = 12;

    public static final String ATR_INTERLINEADO = "edt.interlineado";
    public static final String ATR_LISTA = "edt.lista";

    private AdaptadorDocumento() { }

    private static String elegirFuentePredeterminada() {
        try {
            List<String> fuentes = Arrays.asList(GraphicsEnvironment
                    .getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
            return fuentes.contains("Arial") ? "Arial" : "SansSerif";
        } catch (Exception e) {
            return "SansSerif";
        }
    }

    public static void configurarEstiloBase(StyledDocument doc) {
        Style base = doc.getStyle(StyleContext.DEFAULT_STYLE);
        if (base == null) {
            return;
        }
        StyleConstants.setFontFamily(base, FUENTE_PREDETERMINADA);
        StyleConstants.setFontSize(base, TAMANO_PREDETERMINADO);
        StyleConstants.setForeground(base, Color.BLACK);
    }

 
    public static DocumentoEdt aModelo(StyledDocument doc) {
        DocumentoEdt modelo = new DocumentoEdt();
        int largo = doc.getLength();

        try {
            modelo.setTexto(doc.getText(0, largo));
        } catch (BadLocationException e) {
            modelo.setTexto("");
        }

        int pos = 0;
        while (pos < largo) {
            Element elem = doc.getCharacterElement(pos);
            int fin = Math.min(elem.getEndOffset(), largo);
            if (fin <= pos) {
                break; 
            }
            Run nuevo = runDesde(elem.getAttributes(), pos, fin - pos);

            List<Run> runs = modelo.getRuns();
            Run ultimo = runs.isEmpty() ? null : runs.get(runs.size() - 1);
            if (ultimo != null && ultimo.getFin() == pos && ultimo.mismoFormato(nuevo)) {
                ultimo.setLongitud(ultimo.getLongitud() + nuevo.getLongitud());
            } else {
                modelo.agregarRun(nuevo);
            }
            pos = fin;
        }
        Element raiz = doc.getDefaultRootElement();
        for (int i = 0; i < raiz.getElementCount(); i++) {
            Element p = raiz.getElement(i);
            int inicio = p.getStartOffset();
            if (inicio > largo) {
                break;
            }
            modelo.agregarParrafo(parrafoDesde(p.getAttributes(), inicio));
        }
        return modelo;
    }

    static Run runDesde(AttributeSet a, int inicio, int longitud) {
        int banderas = 0;
        if (StyleConstants.isBold(a))          banderas |= Run.NEGRITA;
        if (StyleConstants.isItalic(a))        banderas |= Run.CURSIVA;
        if (StyleConstants.isUnderline(a))     banderas |= Run.SUBRAYADO;
        if (StyleConstants.isStrikeThrough(a)) banderas |= Run.TACHADO;

        Color color = StyleConstants.getForeground(a);
        Object fondo = a.getAttribute(StyleConstants.Background);
        int resaltado = (fondo instanceof Color)
                ? ((Color) fondo).getRGB() & 0xFFFFFF
                : Run.SIN_RESALTADO;

        return new Run(inicio, longitud,
                StyleConstants.getFontFamily(a),
                StyleConstants.getFontSize(a),
                banderas,
                color.getRGB() & 0xFFFFFF,
                resaltado);
    }

    static Parrafo parrafoDesde(AttributeSet a, int inicio) {
        int alineacion = StyleConstants.getAlignment(a);
        if (alineacion < 0 || alineacion > 3) {
            alineacion = Parrafo.IZQUIERDA;
        }

        Object inter = a.getAttribute(ATR_INTERLINEADO);
        float interlineado = (inter instanceof Float)
                ? (Float) inter
                : 1.0f + StyleConstants.getLineSpacing(a);

        Object lista = a.getAttribute(ATR_LISTA);
        int tipoLista = (lista instanceof Integer) ? (Integer) lista : Parrafo.SIN_LISTA;

        return new Parrafo(inicio, alineacion, interlineado, tipoLista);
    }

    public static void aDocumento(DocumentoEdt modelo, StyledDocument doc) {
        try {
            doc.remove(0, doc.getLength());
            String texto = modelo.getTexto();
            doc.insertString(0, texto, new SimpleAttributeSet());
            int largo = texto.length();

            for (Run r : modelo.getRuns()) {
                int ini = Math.max(0, Math.min(r.getInicio(), largo));
                int fin = Math.max(ini, Math.min(r.getFin(), largo));
                if (fin > ini) {
                    doc.setCharacterAttributes(ini, fin - ini, atributosDe(r), true);
                }
            }

            for (Parrafo p : modelo.getParrafos()) {
                int ini = Math.max(0, Math.min(p.getInicio(), largo));
                doc.setParagraphAttributes(ini, 0, atributosDe(p), false);
            }
        } catch (BadLocationException e) {
            throw new IllegalStateException(e);
        }
    }

    public static SimpleAttributeSet atributosDe(Run r) {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setFontFamily(a, r.getFuente());
        StyleConstants.setFontSize(a, r.getTamano());
        StyleConstants.setBold(a, r.isNegrita());
        StyleConstants.setItalic(a, r.isCursiva());
        StyleConstants.setUnderline(a, r.isSubrayado());
        StyleConstants.setStrikeThrough(a, r.isTachado());
        StyleConstants.setForeground(a, new Color(r.getColor()));
        if (r.tieneResaltado()) {
            StyleConstants.setBackground(a, new Color(r.getResaltado()));
        }
        return a;
    }
    public static SimpleAttributeSet atributosDe(Parrafo p) {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setAlignment(a, p.getAlineacion());
        StyleConstants.setLineSpacing(a, p.getInterlineado() - 1.0f);
        a.addAttribute(ATR_INTERLINEADO, p.getInterlineado());
        a.addAttribute(ATR_LISTA, p.getTipoLista());
        return a;
    }
}
