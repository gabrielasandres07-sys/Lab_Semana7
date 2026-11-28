/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package labsemana7;

import java.nio.file.Paths;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import ui.VentanaPrincipal;

/**
 *
 * @author USER
 */
public class LabSemana7 {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            System.err.println("No se pudo aplicar el Look & Feel del sistema: " + e.getMessage());
        }

        SwingUtilities.invokeLater(() -> {
            VentanaPrincipal ventana = new VentanaPrincipal();
            ventana.setVisible(true);
            if (args.length > 0) {
                ventana.abrirArchivo(Paths.get(args[0]));
            }
        });
    }
    
}