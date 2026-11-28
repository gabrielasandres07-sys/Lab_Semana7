/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ui;

/**
 *
 * @author USER
 */

import editor.io.CabeceraEdt;
import editor.io.EdtExcepcion;
import editor.io.edtReader;
import editor.io.entradaIndice;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;


public class VisorHex extends JDialog {

    private static final int MAX_BYTES = 16 * 1024 * 1024;

    private static final Color C_CABECERA = new Color(0xFFE0B2);
    private static final Color C_INDICE = new Color(0xE1BEE7);
    private static final Color C_CRC = new Color(0xFFCDD2);
    private static final Color C_SIN_ZONA = new Color(0xEEEEEE);
    private static final Color[] C_SECCIONES = {
        new Color(0xE0E0E0),  
        new Color(0xC8E6C9),  
        new Color(0xBBDEFB),  
        new Color(0xFFF59D),  
        new Color(0xF8BBD0),  
        new Color(0xB2EBF2),  
        new Color(0xD7CCC8),  
    };

    private static class Zona {
        final int inicio;
        final int fin;
        final String nombre;
        final Color color;

        Zona(int inicio, int fin, String nombre, Color color) {
            this.inicio = inicio;
            this.fin = fin;
            this.nombre = nombre;
            this.color = color;
        }
    }

    private final byte[] datos;
    private final List<Zona> zonas = new ArrayList<>();
    private final int[] zonaDeByte;
    private final PanelHex panel;

    public static void mostrar(Window padre, Path ruta) {
        try {
            if (Files.size(ruta) > MAX_BYTES) {
                JOptionPane.showMessageDialog(padre, "El archivo es demasiado grande para el visor (máx. 16 MB).",
                        "Visor hexadecimal", JOptionPane.WARNING_MESSAGE);
                return;
            }
            byte[] datos = Files.readAllBytes(ruta);
            new VisorHex(padre, ruta, datos).setVisible(true);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(padre, "No se pudo leer el archivo:\n" + ex.getMessage(),
                    "Visor hexadecimal", JOptionPane.ERROR_MESSAGE);
        }
    }

    private VisorHex(Window padre, Path ruta, byte[] datos) {
        super(padre, "Estructura de " + ruta.getFileName() + " (" + datos.length + " bytes)",
                ModalityType.MODELESS);
        this.datos = datos;
        this.zonaDeByte = new int[datos.length];

        String aviso = calcularZonas(ruta);

        panel = new PanelHex();
        JScrollPane spHex = new JScrollPane(panel);
        spHex.getVerticalScrollBar().setUnitIncrement(panel.altoFila);

        JTable tabla = crearTablaZonas();
        JScrollPane spTabla = new JScrollPane(tabla);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, spTabla, spHex);
        split.setResizeWeight(0.3);
        split.setDividerLocation(200);

        JLabel lblAviso = new JLabel(aviso);
        lblAviso.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        if (aviso.startsWith("⚠")) {
            lblAviso.setForeground(new Color(0xB71C1C));
        }

        setLayout(new BorderLayout());
        add(lblAviso, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        setSize(820, 680);
        setLocationRelativeTo(padre);
    }

    private String calcularZonas(Path ruta) {
        agregarZona(0, 4, "Magic", C_CABECERA);
        agregarZona(4, 6, "Versión", C_CABECERA);
        agregarZona(6, 7, "Banderas", C_CABECERA);
        agregarZona(7, 15, "Fecha de creación", C_CABECERA);
        agregarZona(15, 23, "Fecha de modificación", C_CABECERA);
        agregarZona(23, 25, "N.º de secciones", C_CABECERA);

        try {
            CabeceraEdt cab = new edtReader().leerCabecera(ruta);
            List<entradaIndice> indice = cab.getIndice();
            for (int i = 0; i < indice.size(); i++) {
                entradaIndice e = indice.get(i);
                int ini = 25 + i * 17;
                agregarZona(ini, ini + 17, "Índice: " + e.getNombreSeccion(), C_INDICE);
            }
            for (entradaIndice e : indice) {
                int tipo = e.getTipo();
                Color c = (tipo >= 1 && tipo < C_SECCIONES.length) ? C_SECCIONES[tipo] : C_SIN_ZONA;
                int ini = (int) e.getOffset();
                agregarZona(ini, ini + e.getLongitudAlmacenada(), "Sección " + e.getNombreSeccion(), c);
            }
            agregarZona(datos.length - 4, datos.length, "CRC32", C_CRC);
            return "Archivo EDT válido · versión " + cab.getVersion() + " · "
                    + cab.getNumeroSecciones() + " secciones · "
                    + (cab.isComprimido() ? "comprimido" : "sin comprimir")
                    + " · pase el mouse sobre un byte o elija una zona en la tabla";
        } catch (EdtExcepcion | IOException ex) {
            return "⚠ " + ex.getMessage() + "  (solo se marca la cabecera)";
        }
    }

    private void agregarZona(int inicio, int fin, String nombre, Color color) {
        int ini = Math.max(0, inicio);
        int f = Math.min(datos.length, fin);
        if (f <= ini) return;
        zonas.add(new Zona(ini, f, nombre, color));
        int idx = zonas.size();         
        for (int i = ini; i < f; i++) {
            zonaDeByte[i] = idx;
        }
    }

    private Zona zonaDe(int offset) {
        int idx = zonaDeByte[offset];
        return idx == 0 ? null : zonas.get(idx - 1);
    }

    
    private JTable crearTablaZonas() {
        DefaultTableModel tm = new DefaultTableModel(
                new Object[]{"Zona", "Desde", "Hasta", "Bytes"}, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        for (Zona z : zonas) {
            tm.addRow(new Object[]{z.nombre, z.inicio, z.fin - 1, z.fin - z.inicio});
        }
        JTable tabla = new JTable(tm);
        tabla.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabla.setRowHeight(22);

        DefaultTableCellRenderer render = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                                                           boolean foco, int fila, int col) {
                super.getTableCellRendererComponent(t, v, sel, foco, fila, col);
                if (!sel) {
                    setBackground(zonas.get(fila).color);
                }
                setHorizontalAlignment(col == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);
                return this;
            }
        };
        for (int c = 0; c < 4; c++) {
            tabla.getColumnModel().getColumn(c).setCellRenderer(render);
        }
        tabla.getColumnModel().getColumn(0).setPreferredWidth(260);

        tabla.getSelectionModel().addListSelectionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (!e.getValueIsAdjusting() && fila >= 0) {
                panel.irA(zonas.get(fila));
            }
        });
        return tabla;
    }

    

    private class PanelHex extends JComponent implements Scrollable {

        private static final int BYTES_POR_FILA = 16;
        private final Font fuente = new Font(Font.MONOSPACED, Font.PLAIN, 13);
        private final int altoFila;
        private final int anchoCar;
        private final int xHex;
        private final int xAscii;
        private Zona seleccionada;

        PanelHex() {
            FontMetrics fm = getFontMetrics(fuente);
            altoFila = fm.getHeight() + 2;
            anchoCar = fm.charWidth('0');
            xHex = 10 + anchoCar * 10;
            xAscii = xHex + anchoCar * (BYTES_POR_FILA * 3 + 2);
            setToolTipText("");
            setOpaque(true);
            setBackground(Color.WHITE);
            int filas = (datos.length + BYTES_POR_FILA - 1) / BYTES_POR_FILA;
            setPreferredSize(new Dimension(xAscii + anchoCar * (BYTES_POR_FILA + 2), Math.max(1, filas) * altoFila + 8));
        }

        private int xDeByte(int col) {
            return xHex + anchoCar * (col * 3 + (col >= 8 ? 1 : 0));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Rectangle clip = g.getClipBounds();
            g2.setColor(getBackground());
            g2.fillRect(clip.x, clip.y, clip.width, clip.height);
            g2.setFont(fuente);
            FontMetrics fm = g2.getFontMetrics();

            int filas = (datos.length + BYTES_POR_FILA - 1) / BYTES_POR_FILA;
            int primera = Math.max(0, clip.y / altoFila);
            int ultima = Math.min(filas - 1, (clip.y + clip.height) / altoFila);

            for (int fila = primera; fila <= ultima; fila++) {
                int y = fila * altoFila + 4;
                int base = y + fm.getAscent();
                g2.setColor(Color.GRAY);
                g2.drawString(String.format("%08X", fila * BYTES_POR_FILA), 10, base);

                for (int col = 0; col < BYTES_POR_FILA; col++) {
                    int off = fila * BYTES_POR_FILA + col;
                    if (off >= datos.length) break;
                    Zona z = zonaDe(off);
                    int x = xDeByte(col);
                    int xa = xAscii + col * anchoCar;
                    if (z != null) {
                        g2.setColor(z.color);
                        g2.fillRect(x - 2, y, anchoCar * 2 + 4, altoFila - 1);
                        g2.fillRect(xa, y, anchoCar, altoFila - 1);
                    }
                    if (z != null && z == seleccionada) {
                        g2.setColor(new Color(0x1565C0));
                        g2.drawRect(x - 2, y, anchoCar * 2 + 3, altoFila - 2);
                    }
                    int b = datos[off] & 0xFF;
                    g2.setColor(Color.BLACK);
                    g2.drawString(String.format("%02X", b), x, base);
                    char c = (b >= 32 && b < 127) ? (char) b : '.';
                    g2.setColor(Color.DARK_GRAY);
                    g2.drawString(String.valueOf(c), xa, base);
                }
            }
        }

        
        void irA(Zona z) {
            seleccionada = z;
            int fila = z.inicio / BYTES_POR_FILA;
            scrollRectToVisible(new Rectangle(0, Math.max(0, fila - 2) * altoFila,
                    10, getVisibleRect().height));
            repaint();
        }

        private int offsetEn(int px, int py) {
            int fila = (py - 4) / altoFila;
            if (fila < 0) return -1;
            int col = -1;
            if (px >= xAscii && px < xAscii + BYTES_POR_FILA * anchoCar) {
                col = (px - xAscii) / anchoCar;
            } else {
                for (int c = 0; c < BYTES_POR_FILA; c++) {
                    int x = xDeByte(c);
                    if (px >= x - 2 && px < x + anchoCar * 2 + 2) {
                        col = c;
                        break;
                    }
                }
            }
            if (col < 0) return -1;
            int off = fila * BYTES_POR_FILA + col;
            return off < datos.length ? off : -1;
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            int off = offsetEn(e.getX(), e.getY());
            if (off < 0) return null;
            Zona z = zonaDe(off);
            int b = datos[off] & 0xFF;
            return String.format("<html>Offset <b>%d</b> (0x%X)<br>Byte 0x%02X = %d<br>%s</html>",
                    off, off, b, b, z == null ? "Sin zona" : z.nombre);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return altoFila; }
        @Override public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height - altoFila; }
        @Override public boolean getScrollableTracksViewportWidth() { return false; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}