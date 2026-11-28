/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package ui;

/**
 *
 * @author USER
 */

import editor.io.ArchivoCorruptoException;
import editor.io.ArchivoNoEncontradoException;
import editor.io.ArchivoTruncadoException;
import editor.io.CabeceraEdt;
import editor.io.CampoInvalidoException;
import editor.io.EdtExcepcion;
import editor.io.FormatoInvalidoException;
import editor.io.ResultadoRecuperacion;
import editor.io.VersionNoSoportadaException;
import editor.io.edtReader;
import editor.io.edtWriter;
import editor.io.entradaIndice;
import editor.io.extensionValidaExcep;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultEditorKit;
import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.Element;
import javax.swing.text.StyledDocument;
import javax.swing.undo.CannotRedoException;
import javax.swing.undo.CannotUndoException;
import javax.swing.undo.UndoManager;
import model.DocumentoEdt;

public class VentanaPrincipal extends JFrame {

    private static final String NOMBRE_APP = "Editor EDT";
    private static final int CTRL = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
    private static final SimpleDateFormat FORMATO_FECHA = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");

    private final JTextPane editor = new JTextPane();
    private final BarraHerramientas barra;
    private final UndoManager deshacer = new UndoManager();

    private final JLabel lblArchivo = new JLabel();
    private final JLabel lblPosicion = new JLabel();
    private final JLabel lblConteo = new JLabel();
    private final JLabel lblCompresion = new JLabel();
    private final JCheckBoxMenuItem chkComprimir = new JCheckBoxMenuItem("Comprimir secciones");

    private Action accionDeshacer;
    private Action accionRehacer;

    private Path archivoActual;          
    private boolean modificado;
    private String autor = System.getProperty("user.name", "");
    private String titulo = "";
    private long fechaCreacion;          

    private final DocumentListener oyenteCambios = new DocumentListener() {
        @Override public void insertUpdate(DocumentEvent e)  { marcarModificado(); }
        @Override public void removeUpdate(DocumentEvent e)  { marcarModificado(); }
        @Override public void changedUpdate(DocumentEvent e) { marcarModificado(); }
    };

    public VentanaPrincipal() {
        super(NOMBRE_APP);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1000, 700);
        setMinimumSize(new Dimension(700, 400));
        setLocationRelativeTo(null);

        editor.setMargin(new Insets(20, 30, 20, 30));
        editor.setFont(new Font(AdaptadorDocumento.FUENTE_PREDETERMINADA, Font.PLAIN,
                AdaptadorDocumento.TAMANO_PREDETERMINADO));
        barra = new BarraHerramientas(editor);

        JScrollPane scroll = new JScrollPane(editor);
        scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, new Color(0xD0D0D0)));

        setLayout(new BorderLayout());
        add(barra, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(crearBarraEstado(), BorderLayout.SOUTH);
        setJMenuBar(crearMenu());

        editor.addCaretListener(e -> actualizarEstado());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                salir();
            }
        });

        cargarEnEditor(new DocumentoEdt());
        archivoActual = null;
        fechaCreacion = 0;
        actualizarTitulo();
    }

   
    private JMenuBar crearMenu() {
        JMenuBar mb = new JMenuBar();

        JMenu archivo = new JMenu("Archivo");
        archivo.setMnemonic('A');
        archivo.add(item("Nuevo", KeyEvent.VK_N, 0, e -> nuevo()));
        archivo.add(item("Abrir...", KeyEvent.VK_O, 0, e -> abrir()));
        archivo.add(item("Guardar", KeyEvent.VK_S, 0, e -> guardar()));
        archivo.add(item("Guardar como...", KeyEvent.VK_S, InputEvent.SHIFT_DOWN_MASK, e -> guardarComo()));
        archivo.addSeparator();
        archivo.add(item("Propiedades...", 0, 0, e -> mostrarPropiedades()));
        archivo.addSeparator();
        archivo.add(item("Salir", KeyEvent.VK_Q, 0, e -> salir()));
        mb.add(archivo);

        JMenu editar = new JMenu("Editar");
        editar.setMnemonic('E');
        accionDeshacer = new AbstractAction("Deshacer") {
            @Override public void actionPerformed(ActionEvent e) { deshacer(); }
        };
        accionRehacer = new AbstractAction("Rehacer") {
            @Override public void actionPerformed(ActionEvent e) { rehacer(); }
        };
        accionDeshacer.putValue(Action.ACCELERATOR_KEY, KeyStroke.getKeyStroke(KeyEvent.VK_Z, CTRL));
        accionRehacer.putValue(Action.ACCELERATOR_KEY, KeyStroke.getKeyStroke(KeyEvent.VK_Y, CTRL));
        editar.add(accionDeshacer);
        editar.add(accionRehacer);
        editar.addSeparator();
        editar.add(itemAccion("Cortar", new DefaultEditorKit.CutAction(), KeyEvent.VK_X));
        editar.add(itemAccion("Copiar", new DefaultEditorKit.CopyAction(), KeyEvent.VK_C));
        editar.add(itemAccion("Pegar", new DefaultEditorKit.PasteAction(), KeyEvent.VK_V));
        editar.addSeparator();
        editar.add(item("Seleccionar todo", KeyEvent.VK_A, 0, e -> editor.selectAll()));
        mb.add(editar);

        // --- Formato ---
        JMenu formato = new JMenu("Formato");
        formato.setMnemonic('F');
        formato.add(item("Negrita", KeyEvent.VK_B, 0, e -> barra.alternarNegrita()));
        formato.add(item("Cursiva", KeyEvent.VK_I, 0, e -> barra.alternarCursiva()));
        formato.add(item("Subrayado", KeyEvent.VK_U, 0, e -> barra.alternarSubrayado()));
        formato.add(item("Tachado", KeyEvent.VK_T, InputEvent.SHIFT_DOWN_MASK, e -> barra.alternarTachado()));
        formato.addSeparator();
        formato.add(item("Color de fuente...", 0, 0, e -> barra.elegirColor()));
        formato.add(item("Color de resaltado...", 0, 0, e -> barra.elegirResaltado()));
        formato.add(item("Quitar resaltado", 0, 0, e -> barra.quitarResaltado()));
        formato.addSeparator();
        formato.add(item("Quitar formato", KeyEvent.VK_SPACE, 0, e -> barra.quitarFormato()));
        mb.add(formato);

        JMenu herramientas = new JMenu("Herramientas");
        herramientas.setMnemonic('H');
        chkComprimir.addActionListener(e -> {
            marcarModificado();
            actualizarEstado();
        });
        herramientas.add(chkComprimir);
        herramientas.add(item("Comparar compresión...", 0, 0, e -> compararCompresion()));
        herramientas.addSeparator();
        herramientas.add(item("Ver estructura (hex)", KeyEvent.VK_H, InputEvent.SHIFT_DOWN_MASK,
                e -> verEstructura()));
        herramientas.add(item("Abrir archivo en visor hex...", 0, 0, e -> abrirEnVisorHex()));
        herramientas.addSeparator();
        herramientas.add(item("Autor y título...", 0, 0, e -> editarMetadatos()));
        mb.add(herramientas);

        actualizarDeshacer();
        return mb;
    }

    private JMenuItem item(String texto, int tecla, int modificadores,
                           java.awt.event.ActionListener accion) {
        JMenuItem it = new JMenuItem(texto);
        if (tecla != 0) {
            it.setAccelerator(KeyStroke.getKeyStroke(tecla, CTRL | modificadores));
        }
        it.addActionListener(accion);
        return it;
    }

    private JMenuItem itemAccion(String texto, Action accion, int tecla) {
        JMenuItem it = new JMenuItem(accion);
        it.setText(texto);
        it.setAccelerator(KeyStroke.getKeyStroke(tecla, CTRL));
        return it;
    }

  
    private JPanel crearBarraEstado() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createEmptyBorder(3, 10, 3, 10));
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.insets = new Insets(0, 0, 0, 20);

        c.gridx = 0;
        c.weightx = 1;
        c.anchor = GridBagConstraints.WEST;
        p.add(lblArchivo, c);

        c.weightx = 0;
        c.gridx = 1;
        p.add(lblPosicion, c);
        c.gridx = 2;
        p.add(lblConteo, c);
        c.gridx = 3;
        c.insets = new Insets(0, 0, 0, 0);
        p.add(lblCompresion, c);

        Font f = lblArchivo.getFont().deriveFont(12f);
        for (JLabel l : new JLabel[]{lblArchivo, lblPosicion, lblConteo, lblCompresion}) {
            l.setFont(f);
        }
        return p;
    }

    private void actualizarEstado() {
        String nombre = archivoActual == null ? "Sin título" : archivoActual.getFileName().toString();
        lblArchivo.setText(nombre + (modificado ? " *" : ""));

        StyledDocument doc = editor.getStyledDocument();
        int pos = editor.getCaretPosition();
        Element raiz = doc.getDefaultRootElement();
        int linea = raiz.getElementIndex(pos);
        int columna = pos - raiz.getElement(linea).getStartOffset();
        lblPosicion.setText("Lín " + (linea + 1) + ", Col " + (columna + 1));

        String texto;
        try {
            texto = doc.getText(0, doc.getLength());
        } catch (BadLocationException e) {
            texto = "";
        }
        String limpio = texto.trim();
        int palabras = limpio.isEmpty() ? 0 : limpio.split("\\s+").length;
        lblConteo.setText(palabras + " palabras · " + texto.length() + " caracteres");

        lblCompresion.setText(chkComprimir.isSelected() ? "Comprimido" : "Sin comprimir");
    }

    private void actualizarTitulo() {
        String nombre = archivoActual == null ? "Sin título" : archivoActual.getFileName().toString();
        setTitle((modificado ? "*" : "") + nombre + " - " + NOMBRE_APP);
        actualizarEstado();
    }

    private void marcarModificado() {
        if (!modificado) {
            modificado = true;
            actualizarTitulo();
        } else {
            actualizarEstado();
        }
    }

   
    private void cargarEnEditor(DocumentoEdt modelo) {
        StyledDocument doc = new DefaultStyledDocument();
        AdaptadorDocumento.configurarEstiloBase(doc);
        AdaptadorDocumento.aDocumento(modelo, doc);

        editor.setStyledDocument(doc);
        AdaptadorDocumento.configurarEstiloBase(doc);   
        doc.addDocumentListener(oyenteCambios);
        doc.addUndoableEditListener(e -> {
            deshacer.addEdit(e.getEdit());
            actualizarDeshacer();
        });
        deshacer.discardAllEdits();
        actualizarDeshacer();

        autor = modelo.getAutor().isEmpty() ? System.getProperty("user.name", "") : modelo.getAutor();
        titulo = modelo.getTitulo();
        chkComprimir.setSelected(modelo.isComprimido());
        modificado = false;
        editor.setCaretPosition(0);
        barra.actualizarDesdeCursor();
        actualizarTitulo();
    }

 

    private void nuevo() {
        if (!confirmarDescartar()) return;
        cargarEnEditor(new DocumentoEdt());
        archivoActual = null;
        fechaCreacion = 0;
        actualizarTitulo();
    }

    private void abrir() {
        if (!confirmarDescartar()) return;
        JFileChooser fc = crearSelector();
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        abrirArchivo(fc.getSelectedFile().toPath());
    }

    public void abrirArchivo(Path ruta) {
        edtReader lector = new edtReader();
        try {
            DocumentoEdt modelo = lector.leer(ruta);
            cargarEnEditor(modelo);
            archivoActual = ruta;
            fechaCreacion = modelo.getFechaCreacion();
            actualizarTitulo();
        } catch (ArchivoCorruptoException ex) {
            ofrecerRecuperacion(ruta, ex);
        } catch (ArchivoNoEncontradoException ex) {
            error("Archivo no encontrado", ex.getMessage());
        } catch (extensionValidaExcep ex) {
            error("Extensión no válida", ex.getMessage());
        } catch (FormatoInvalidoException ex) {
            error("No es un archivo EDT", ex.getMessage());
        } catch (VersionNoSoportadaException ex) {
            error("Versión no soportada", ex.getMessage());
        } catch (ArchivoTruncadoException ex) {
            error("Archivo incompleto", ex.getMessage());
        } catch (CampoInvalidoException ex) {
            error("Archivo con datos inválidos", ex.getMessage());
        } catch (EdtExcepcion ex) {
            error("Error al abrir", ex.getMessage());
        } catch (IOException ex) {
            error("Error de lectura", "No se pudo leer el archivo:\n" + ex.getMessage());
        } catch (RuntimeException ex) {
            error("Error inesperado", "El archivo no se pudo abrir:\n" + ex);
        }
    }

    private void ofrecerRecuperacion(Path ruta, ArchivoCorruptoException ex) {
        int r = JOptionPane.showConfirmDialog(this,
                ex.getMessage() + "\n\n¿Intentar una recuperación parcial (cargar el texto legible)?",
                "Archivo corrupto", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (r != JOptionPane.YES_OPTION) return;

        try {
            ResultadoRecuperacion res = new edtReader().recuperarParcial(ruta);
            if (!res.isTextoRecuperado()) {
                error("Recuperación fallida", "No se pudo recuperar el texto del archivo.");
                return;
            }
            cargarEnEditor(res.getDocumento());
            archivoActual = null;     
            fechaCreacion = res.getDocumento().getFechaCreacion();
            modificado = true;
            actualizarTitulo();

            StringBuilder sb = new StringBuilder("Se recuperó el texto. Guarde el documento con otro nombre.");
            if (!res.getAdvertencias().isEmpty()) {
                sb.append("\n\nDetalles:");
                for (String a : res.getAdvertencias()) {
                    sb.append("\n• ").append(a);
                }
            }
            JOptionPane.showMessageDialog(this, sb.toString(), "Recuperación parcial",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (EdtExcepcion | IOException | RuntimeException e2) {
            error("Recuperación fallida", e2.getMessage());
        }
    }

    private boolean guardar() {
        if (archivoActual == null) {
            return guardarComo();
        }
        return guardarEn(archivoActual);
    }

    private boolean guardarComo() {
        JFileChooser fc = crearSelector();
        if (archivoActual != null) {
            fc.setSelectedFile(archivoActual.toFile());
        }
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return false;

        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".edt")) {
            f = new File(f.getParentFile(), f.getName() + ".edt");
        }
        if (f.exists() && (archivoActual == null || !f.toPath().equals(archivoActual))) {
            int r = JOptionPane.showConfirmDialog(this,
                    "El archivo «" + f.getName() + "» ya existe. ¿Desea reemplazarlo?",
                    "Confirmar", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (r != JOptionPane.YES_OPTION) return false;
        }
        return guardarEn(f.toPath());
    }

    private boolean guardarEn(Path ruta) {
        try {
            DocumentoEdt modelo = crearModelo();
            new edtWriter().escribir(modelo, ruta.toFile());
            archivoActual = ruta;
            fechaCreacion = modelo.getFechaCreacion();
            modificado = false;
            actualizarTitulo();
            return true;
        } catch (EdtExcepcion ex) {
            error("No se pudo guardar", ex.getMessage());
        } catch (IOException ex) {
            error("No se pudo guardar", "Error al escribir el archivo:\n" + ex.getMessage());
        }
        return false;
    }

    private DocumentoEdt crearModelo() {
        DocumentoEdt modelo = AdaptadorDocumento.aModelo(editor.getStyledDocument());
        modelo.setAutor(autor);
        modelo.setTitulo(titulo);
        modelo.setComprimido(chkComprimir.isSelected());
        if (fechaCreacion > 0) {
            modelo.setFechaCreacion(fechaCreacion);   
        }
        return modelo;
    }

    private boolean confirmarDescartar() {
        if (!modificado) return true;
        String nombre = archivoActual == null ? "Sin título" : archivoActual.getFileName().toString();
        int r = JOptionPane.showConfirmDialog(this,
                "¿Desea guardar los cambios en «" + nombre + "»?",
                NOMBRE_APP, JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (r == JOptionPane.YES_OPTION) return guardar();
        return r == JOptionPane.NO_OPTION;
    }

    private void salir() {
        if (confirmarDescartar()) {
            dispose();
            System.exit(0);
        }
    }

    private JFileChooser crearSelector() {
        JFileChooser fc = new JFileChooser(archivoActual != null
                ? archivoActual.toFile().getParentFile()
                : new File(System.getProperty("user.dir")));
        fc.setFileFilter(new FileNameExtensionFilter("Documentos EDT (*.edt)", "edt"));
        return fc;
    }

  
    private void deshacer() {
        try {
            if (deshacer.canUndo()) deshacer.undo();
        } catch (CannotUndoException ignorada) {
            Toolkit.getDefaultToolkit().beep();
        }
        actualizarDeshacer();
    }

    private void rehacer() {
        try {
            if (deshacer.canRedo()) deshacer.redo();
        } catch (CannotRedoException ignorada) {
            Toolkit.getDefaultToolkit().beep();
        }
        actualizarDeshacer();
    }

    private void actualizarDeshacer() {
        if (accionDeshacer != null) {
            accionDeshacer.setEnabled(deshacer.canUndo());
            accionRehacer.setEnabled(deshacer.canRedo());
        }
    }

  
    private void verEstructura() {
        if (archivoActual == null) {
            JOptionPane.showMessageDialog(this,
                    "Guarde el documento primero: el visor muestra el archivo .edt tal como está en disco.",
                    "Ver estructura", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (modificado) {
            int r = JOptionPane.showConfirmDialog(this,
                    "Hay cambios sin guardar. ¿Guardar antes de ver la estructura?",
                    "Ver estructura", JOptionPane.YES_NO_CANCEL_OPTION);
            if (r == JOptionPane.CANCEL_OPTION || r == JOptionPane.CLOSED_OPTION) return;
            if (r == JOptionPane.YES_OPTION && !guardar()) return;
        }
        VisorHex.mostrar(this, archivoActual);
    }

  
    private void abrirEnVisorHex() {
        JFileChooser fc = crearSelector();
        fc.setAcceptAllFileFilterUsed(true);
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            VisorHex.mostrar(this, fc.getSelectedFile().toPath());
        }
    }

    private void compararCompresion() {
        try {
            DocumentoEdt modelo = crearModelo();
            long fecha = System.currentTimeMillis();
            byte[] sin = new edtWriter().escribirBytesConFecha(modelo, false, fecha);
            byte[] con = new edtWriter().escribirBytesConFecha(modelo, true, fecha);

            DefaultTableModel tm = new DefaultTableModel(
                    new Object[]{"Sección", "Sin comprimir", "Comprimido", "Ahorro"}, 0);
            ByteBuffer bSin = ByteBuffer.wrap(sin);
            ByteBuffer bCon = ByteBuffer.wrap(con);
            int n = bSin.getShort(23);
            for (int i = 0; i < n; i++) {
                int pos = 25 + i * 17;
                byte tipo = bSin.get(pos);
                int largoSin = bSin.getInt(pos + 9);
                int largoCon = bCon.getInt(pos + 9);
                tm.addRow(new Object[]{nombreSeccion(tipo), largoSin + " B", largoCon + " B",
                        porcentaje(largoSin, largoCon)});
            }
            tm.addRow(new Object[]{"Archivo completo", sin.length + " B", con.length + " B",
                    porcentaje(sin.length, con.length)});

            JTable tabla = new JTable(tm);
            tabla.setEnabled(false);
            JScrollPane sp = new JScrollPane(tabla);
            sp.setPreferredSize(new Dimension(480, 130));

            String nota = con.length >= sin.length
                    ? "Con textos cortos, Deflater agrega bytes de control y el archivo puede crecer."
                    : "La compresión reduce el archivo en " + (sin.length - con.length) + " bytes.";
            JOptionPane.showMessageDialog(this, new Object[]{sp, nota},
                    "Comparar compresión", JOptionPane.INFORMATION_MESSAGE);
        } catch (EdtExcepcion ex) {
            error("Comparar compresión", ex.getMessage());
        }
    }

    private static String nombreSeccion(byte tipo) {
        switch (tipo) {
            case 1: return "Metadatos";
            case 2: return "Texto";
            case 3: return "Estilos";
            case 4: return "Párrafos";
            default: return "Sección " + tipo;
        }
    }

    private static String porcentaje(long antes, long despues) {
        if (antes == 0) return "-";
        return String.format("%.1f %%", 100.0 * (antes - despues) / antes);
    }

    private void mostrarPropiedades() {
        if (archivoActual == null) {
            JOptionPane.showMessageDialog(this,
                    "Título: " + (titulo.isEmpty() ? "(sin título)" : titulo)
                            + "\nAutor: " + autor
                            + "\n\nEl documento todavía no se ha guardado.",
                    "Propiedades", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        try {
            edtReader lector = new edtReader();
            CabeceraEdt cab = lector.leerCabecera(archivoActual);
            DocumentoEdt meta = lector.leerMetadatosRapido(archivoActual);

            DefaultTableModel tm = new DefaultTableModel(
                    new Object[]{"Sección", "Offset", "Almacenada", "Original"}, 0);
            for (entradaIndice e : cab.getIndice()) {
                tm.addRow(new Object[]{e.getNombreSeccion(), e.getOffset(),
                        e.getLongitudAlmacenada() + " B", e.getLongitudOriginal() + " B"});
            }
            JTable tabla = new JTable(tm);
            tabla.setEnabled(false);
            JScrollPane sp = new JScrollPane(tabla);
            sp.setPreferredSize(new Dimension(460, 130));

            String info = "Archivo: " + archivoActual.getFileName()
                    + "\nTítulo: " + (meta.getTitulo().isEmpty() ? "(sin título)" : meta.getTitulo())
                    + "\nAutor: " + meta.getAutor()
                    + "\nCreado: " + FORMATO_FECHA.format(new Date(cab.getFechaCreacion()))
                    + "\nModificado: " + FORMATO_FECHA.format(new Date(cab.getFechaModificacion()))
                    + "\nTamaño: " + cab.getTamanoArchivo() + " bytes"
                    + "\nVersión del formato: " + cab.getVersion()
                    + "\nComprimido: " + (cab.isComprimido() ? "sí" : "no")
                    + String.format("%nCRC32: 0x%08X", cab.getCrc32Almacenado())
                    + "\n\nÍndice (" + cab.getNumeroSecciones() + " secciones):";
            JOptionPane.showMessageDialog(this, new Object[]{info, sp},
                    "Propiedades", JOptionPane.INFORMATION_MESSAGE);
        } catch (EdtExcepcion | IOException ex) {
            error("Propiedades", ex.getMessage());
        }
    }

    private void editarMetadatos() {
        JTextField txtAutor = new JTextField(autor, 25);
        JTextField txtTitulo = new JTextField(titulo, 25);
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0; c.gridy = 0; p.add(new JLabel("Título:"), c);
        c.gridx = 1; p.add(txtTitulo, c);
        c.gridx = 0; c.gridy = 1; p.add(new JLabel("Autor:"), c);
        c.gridx = 1; p.add(txtAutor, c);

        int r = JOptionPane.showConfirmDialog(this, p, "Autor y título",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r == JOptionPane.OK_OPTION) {
            autor = txtAutor.getText().trim();
            titulo = txtTitulo.getText().trim();
            marcarModificado();
        }
    }

    private void error(String titulo, String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, titulo, JOptionPane.ERROR_MESSAGE);
    }
}
