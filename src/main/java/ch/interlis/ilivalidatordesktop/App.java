package ch.interlis.ilivalidatordesktop;

import com.formdev.flatlaf.FlatLightLaf;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import java.awt.Color;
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
        // macOS-specific: enforce Aqua (light) appearance BEFORE AWT/Swing init
        if (System.getProperty("os.name").toLowerCase().contains("mac")) {
            System.setProperty("apple.awt.application.name", "ilivalidator");
            System.setProperty("apple.awt.application.appearance", "NSAppearanceNameAqua");
        }

        // Initialize FlatLaf Look & Feel BEFORE any Swing component exists.
        FlatLightLaf.setup();

        // FlatLaf Light uses a slightly lighter color for MenuBar than Panel.
        // Override it globally so the menubar blends with the rest of the UI.
        Color panelBg = UIManager.getColor("Panel.background");
        if (panelBg != null) {
            UIManager.put("MenuBar.background", new ColorUIResource(panelBg));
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
