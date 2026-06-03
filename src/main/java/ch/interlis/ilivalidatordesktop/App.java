package ch.interlis.ilivalidatordesktop;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import ch.interlis.ilivalidatordesktop.ui.MainFrame;

/**
 * Application entry point for ilivalidator-desktop.
 *
 * <p>FlatLaf must be initialized before any Swing component is created.
 * This follows the specification requirement:<br>
 * <em>"FlatLaf soll vor der Erzeugung irgendeiner Swing-Komponente
 * initialisiert werden, z.B. mit {@code FlatLightLaf.setup()}."</em></p>
 */
public class App {

    public static void main(String[] args) {
        // Initialize FlatLaf Look & Feel BEFORE any Swing component exists.
        FlatLightLaf.setup();

        // macOS-specific: show application name in menu bar
        if (System.getProperty("os.name").toLowerCase().contains("mac")) {
            System.setProperty("apple.awt.application.name", "ilivalidator");
        }

        // Create and show the main frame on the Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.put("defaultFont", UIManager.getFont("Label.font").deriveFont(13f));
                MainFrame frame = new MainFrame();
                frame.setVisible(true);
            } catch (Exception e) {
                e.printStackTrace();
                System.exit(1);
            }
        });
    }
}
