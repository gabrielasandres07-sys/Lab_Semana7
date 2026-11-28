/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ui;

/**
 *
 * @author USER
 */

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import javax.swing.ButtonGroup;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JTextPane;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.SwingUtilities;
import javax.swing.text.AttributeSet;
import javax.swing.text.Element;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import model.Parrafo;

public class BarraHerramientas extends JToolBar {

    private static final Integer[] TAMANOS ={8, 9, 10, 11, 12, 14, 16, 18, 20, 22, 24, 26, 28, 36, 48, 72};
    private static final Float[] INTERLINEADOS = {1.0f, 1.15f, 1.5f, 2.0f, 2.5f, 3.0f};
    public static final int TAMANO_MIN = 8;
    public static final int TAMANO_MAX = 72;

    private final JTextPane editor;

    private final JComboBox<String> comboFuente;
    private final JComboBox<Integer> comboTamano;
    private final JButton btnColor;
    private final JButton btnResaltado;
    private final JToggleButton tglNegrita;
    private final JToggleButton tglCursiva;
    private final JToggleButton tglSubrayado;
    private final JToggleButton tglTachado;
    private final JToggleButton tglIzquierda;
    private final JToggleButton tglCentro;
    private final JToggleButton tglDerecha;
    private final JToggleButton tglJustificado;
    private final JComboBox<Float> comboInterlineado;

    private final IconoColor iconoColor = new IconoColor("A", Color.BLACK);
    private final IconoColor iconoResaltado = new IconoColor("ab", Color.YELLOW);
    private Color ultimoResaltado = Color.YELLOW;

    private boolean actualizando = false;

    public BarraHerramientas(JTextPane editor) {
        super("Formato");
        this.editor = editor;
        setFloatable(false);
        setRollover(true);

        String[] fuentes = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        comboFuente = new JComboBox<>(fuentes);
        comboFuente.setToolTipText("Fuente");
        comboFuente.setMaximumRowCount(20);
        fijarTamano(comboFuente, 180);
        comboFuente.addActionListener(e -> {
            if (actualizando) return;
            String f = (String) comboFuente.getSelectedItem();
            if (f != null) {
                SimpleAttributeSet a = new SimpleAttributeSet();
                StyleConstants.setFontFamily(a, f);
                aplicarCaracter(a);
            }
        });

        comboTamano = new JComboBox<>(TAMANOS);
        comboTamano.setEditable(true);
        comboTamano.setToolTipText("Tamaño de fuente (8 a 72)");
        fijarTamano(comboTamano, 64);
        comboTamano.addActionListener(e -> {
            if (actualizando) return;
            Integer t = leerTamano();
            if (t == null) {
                java.awt.Toolkit.getDefaultToolkit().beep();
                JOptionPane.showMessageDialog(this,"El tamaño debe ser un número entre " + TAMANO_MIN + " y " + TAMANO_MAX + ".","Tamaño no válido", JOptionPane.WARNING_MESSAGE);
                actualizarDesdeCursor();
                return;
            }
            SimpleAttributeSet a = new SimpleAttributeSet();
            StyleConstants.setFontSize(a, t);
            aplicarCaracter(a);
        });

        tglNegrita = crearToggle("<html><b>N</b></html>", "Negrita (Ctrl+B)");
        tglCursiva = crearToggle("<html><i>K</i></html>", "Cursiva (Ctrl+I)");
        tglSubrayado = crearToggle("<html><u>S</u></html>", "Subrayado (Ctrl+U)");
        tglTachado = crearToggle("<html><s>abc</s></html>", "Tachado");
        tglNegrita.addActionListener(e -> { if (!actualizando) alternarNegrita(); });
        tglCursiva.addActionListener(e -> { if (!actualizando) alternarCursiva(); });
        tglSubrayado.addActionListener(e -> { if (!actualizando) alternarSubrayado(); });
        tglTachado.addActionListener(e -> { if (!actualizando) alternarTachado(); });

        btnColor = new JButton(iconoColor);
        btnColor.setToolTipText("Color de fuente");
        btnColor.setFocusable(false);
        btnColor.addActionListener(e -> elegirColor());

        btnResaltado = new JButton(iconoResaltado);
        btnResaltado.setToolTipText("Color de resaltado");
        btnResaltado.setFocusable(false);
        btnResaltado.addActionListener(e -> elegirResaltado());

        tglIzquierda = crearToggleAlineacion(Parrafo.IZQUIERDA, "Alinear a la izquierda");
        tglCentro = crearToggleAlineacion(Parrafo.CENTRO, "Centrar");
        tglDerecha = crearToggleAlineacion(Parrafo.DERECHA, "Alinear a la derecha");
        tglJustificado = crearToggleAlineacion(Parrafo.JUSTIFICADO, "Justificar");
        ButtonGroup grupo = new ButtonGroup();
        grupo.add(tglIzquierda);
        grupo.add(tglCentro);
        grupo.add(tglDerecha);
        grupo.add(tglJustificado);

        comboInterlineado = new JComboBox<>(INTERLINEADOS);
        comboInterlineado.setToolTipText("Interlineado");
        fijarTamano(comboInterlineado, 60);
        comboInterlineado.addActionListener(e -> {
            if (actualizando) return;
            Float v = (Float) comboInterlineado.getSelectedItem();
            if (v != null) {
                SimpleAttributeSet a = new SimpleAttributeSet();
                StyleConstants.setLineSpacing(a, v - 1.0f);
                a.addAttribute(AdaptadorDocumento.ATR_INTERLINEADO, v);
                aplicarParrafo(a);
            }
        });

        add(comboFuente);
        addSeparator(new Dimension(4, 0));
        add(comboTamano);
        addSeparator();
        add(tglNegrita);
        add(tglCursiva);
        add(tglSubrayado);
        add(tglTachado);
        addSeparator();
        add(btnColor);
        add(btnResaltado);
        addSeparator();
        add(tglIzquierda);
        add(tglCentro);
        add(tglDerecha);
        add(tglJustificado);
        addSeparator();
        add(comboInterlineado);
        editor.addCaretListener(e -> SwingUtilities.invokeLater(this::actualizarDesdeCursor));
        actualizarDesdeCursor();
    }


    public void alternarNegrita() {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setBold(a, !StyleConstants.isBold(atributosActuales()));
        aplicarCaracter(a);
    }

    public void alternarCursiva() {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setItalic(a, !StyleConstants.isItalic(atributosActuales()));
        aplicarCaracter(a);
    }

    public void alternarSubrayado() {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setUnderline(a, !StyleConstants.isUnderline(atributosActuales()));
        aplicarCaracter(a);
    }

    public void alternarTachado() {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setStrikeThrough(a, !StyleConstants.isStrikeThrough(atributosActuales()));
        aplicarCaracter(a);
    }

    public void elegirColor() {
        Color actual = StyleConstants.getForeground(atributosActuales());
        Color c = JColorChooser.showDialog(SwingUtilities.getWindowAncestor(this),"Color de fuente", actual);
        if (c != null) {
            SimpleAttributeSet a = new SimpleAttributeSet();
            StyleConstants.setForeground(a, c);
            aplicarCaracter(a);
        }
    }

    public void elegirResaltado() {
        Color c = JColorChooser.showDialog(SwingUtilities.getWindowAncestor(this),
                "Color de resaltado", ultimoResaltado);
        if (c != null) {
            ultimoResaltado = c;
            SimpleAttributeSet a = new SimpleAttributeSet();
            StyleConstants.setBackground(a, c);
            aplicarCaracter(a);
        }
    }

    public void quitarResaltado() {
        quitarAtributo(StyleConstants.Background);
    }

    public void quitarFormato() {
        int s = editor.getSelectionStart();
        int e = editor.getSelectionEnd();
        if (s != e) {
            editor.getStyledDocument().setCharacterAttributes(s, e - s, new SimpleAttributeSet(), true);
        }
        MutableAttributeSet entrada = editor.getInputAttributes();
        entrada.removeAttributes(new SimpleAttributeSet(entrada));
        editor.requestFocusInWindow();
        actualizarDesdeCursor();
    }

    public void alinear(int alineacion) {
        SimpleAttributeSet a = new SimpleAttributeSet();
        StyleConstants.setAlignment(a, alineacion);
        aplicarParrafo(a);
    }

    private void aplicarCaracter(AttributeSet a) {
        StyledDocument doc = editor.getStyledDocument();
        int s = editor.getSelectionStart();
        int e = editor.getSelectionEnd();
        if (s != e) {
            doc.setCharacterAttributes(s, e - s, a, false);
        }
        editor.getInputAttributes().addAttributes(a);
        editor.requestFocusInWindow();
        actualizarDesdeCursor();
    }
    private void aplicarParrafo(AttributeSet a) {
        int s = editor.getSelectionStart();
        int e = editor.getSelectionEnd();
        editor.getStyledDocument().setParagraphAttributes(s, e - s, a, false);
        editor.requestFocusInWindow();
        actualizarDesdeCursor();
    }

    private void quitarAtributo(Object clave) {
        StyledDocument doc = editor.getStyledDocument();
        int s = editor.getSelectionStart();
        int e = editor.getSelectionEnd();
        int pos = s;
        while (pos < e) {
            Element elem = doc.getCharacterElement(pos);
            int fin = Math.min(elem.getEndOffset(), e);
            SimpleAttributeSet copia = new SimpleAttributeSet(elem.getAttributes());
            copia.removeAttribute(clave);
            doc.setCharacterAttributes(pos, fin - pos, copia, true);
            pos = fin;
        }
        editor.getInputAttributes().removeAttribute(clave);
        editor.requestFocusInWindow();
        actualizarDesdeCursor();
    }

 
    private AttributeSet atributosActuales() {
        StyledDocument doc = editor.getStyledDocument();
        int s = editor.getSelectionStart();
        int e = editor.getSelectionEnd();
        if (s != e) {
            return doc.getCharacterElement(s).getAttributes();
        }
        int pos = Math.max(0, s - 1);
        AttributeSet delElemento = doc.getCharacterElement(pos).getAttributes();
        SimpleAttributeSet combinado = new SimpleAttributeSet();
        combinado.setResolveParent(delElemento);             
        combinado.addAttributes(editor.getInputAttributes());
        return combinado;
    }

    private AttributeSet atributosParrafoActual() {
        return editor.getStyledDocument()
                .getParagraphElement(editor.getSelectionStart()).getAttributes();
    }

    public void actualizarDesdeCursor() {
        actualizando = true;
        try {
            AttributeSet a = atributosActuales();
            comboFuente.setSelectedItem(StyleConstants.getFontFamily(a));
            comboTamano.setSelectedItem(StyleConstants.getFontSize(a));
            tglNegrita.setSelected(StyleConstants.isBold(a));
            tglCursiva.setSelected(StyleConstants.isItalic(a));
            tglSubrayado.setSelected(StyleConstants.isUnderline(a));
            tglTachado.setSelected(StyleConstants.isStrikeThrough(a));
            iconoColor.setColor(StyleConstants.getForeground(a));
            btnColor.repaint();

            AttributeSet p = atributosParrafoActual();
            switch (StyleConstants.getAlignment(p)) {
                case StyleConstants.ALIGN_CENTER:    tglCentro.setSelected(true); break;
                case StyleConstants.ALIGN_RIGHT:     tglDerecha.setSelected(true); break;
                case StyleConstants.ALIGN_JUSTIFIED: tglJustificado.setSelected(true); break;
                default:                             tglIzquierda.setSelected(true);
            }
            Object inter = p.getAttribute(AdaptadorDocumento.ATR_INTERLINEADO);
            float v = (inter instanceof Float) ? (Float) inter : 1.0f + StyleConstants.getLineSpacing(p);
            comboInterlineado.setSelectedItem(v);
        } finally {
            actualizando = false;
        }
    }



    private Integer leerTamano() {
        Object v = comboTamano.getSelectedItem();
        try {
            int t = (v instanceof Integer) ? (Integer) v : Integer.parseInt(String.valueOf(v).trim());
            return (t >= TAMANO_MIN && t <= TAMANO_MAX) ? t : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private JToggleButton crearToggle(String texto, String ayuda) {
        JToggleButton b = new JToggleButton(texto);
        b.setToolTipText(ayuda);
        b.setFocusable(false);
        b.setFont(b.getFont().deriveFont(Font.PLAIN, 14f));
        Dimension d = new Dimension(34, 28);
        b.setPreferredSize(d);
        b.setMaximumSize(d);
        return b;
    }

    private JToggleButton crearToggleAlineacion(int alineacion, String ayuda) {
        JToggleButton b = new JToggleButton(new IconoAlineacion(alineacion));
        b.setToolTipText(ayuda);
        b.setFocusable(false);
        b.addActionListener(e -> { if (!actualizando) alinear(alineacion); });
        return b;
    }

    private static void fijarTamano(Component c, int ancho) {
        Dimension d = new Dimension(ancho, 26);
        c.setPreferredSize(d);
        c.setMaximumSize(d);
    }
    private static class IconoColor implements Icon {
        private final String letra;
        private Color color;

        IconoColor(String letra, Color color) {
            this.letra = letra;
            this.color = color;
        }

        void setColor(Color c) { this.color = c == null ? Color.BLACK : c; }

        @Override public int getIconWidth() { return 20; }
        @Override public int getIconHeight() { return 20; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setFont(new Font("SansSerif", Font.BOLD, letra.length() > 1 ? 10 : 13));
            g2.setColor(c.isEnabled() ? Color.DARK_GRAY : Color.LIGHT_GRAY);
            int ancho = g2.getFontMetrics().stringWidth(letra);
            g2.drawString(letra, x + (20 - ancho) / 2, y + 13);
            g2.setColor(color);
            g2.fillRect(x + 2, y + 15, 16, 4);
            g2.setColor(Color.GRAY);
            g2.drawRect(x + 2, y + 15, 15, 3);
            g2.dispose();
        }
    }

    private static class IconoAlineacion implements Icon {
        private final int alineacion;

        IconoAlineacion(int alineacion) { this.alineacion = alineacion; }

        @Override public int getIconWidth() { return 18; }
        @Override public int getIconHeight() { return 16; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(Color.DARK_GRAY);
            g2.setStroke(new BasicStroke(2f));
            int[] largos = {16, 10, 16, 8};
            for (int i = 0; i < 4; i++) {
                int largo = alineacion == Parrafo.JUSTIFICADO ? 16 : largos[i];
                int x0;
                switch (alineacion) {
                    case Parrafo.CENTRO:  x0 = x + 1 + (16 - largo) / 2; break;
                    case Parrafo.DERECHA: x0 = x + 1 + 16 - largo; break;
                    default:              x0 = x + 1;
                }
                int yy = y + 2 + i * 4;
                g2.drawLine(x0, yy, x0 + largo, yy);
            }
            g2.dispose();
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        for (Component c : getComponents()) {
            c.setEnabled(enabled);
        }
    }
}