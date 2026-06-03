package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * About dialog showing ilivalidator version and application info.
 */
public class AboutDialog extends JDialog {

    public AboutDialog(Frame owner) {
        super(owner, UiText.get("dialog.about.title"), true);
        initialize();
    }

    private void initialize() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new MigLayout("insets 16 16 16 16, fillx", "[grow]", "[][][][][]"));

        JLabel titleLabel = new JLabel("ilivalidator-desktop");
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 20f));
        panel.add(titleLabel, "cell 0 0, wrap");

        panel.add(new JLabel(UiText.get("dialog.about.version.app") + " " + getAppVersion()), "cell 0 1, wrap");
        panel.add(new JLabel(UiText.get("dialog.about.version.ilivalidator") + " " + getIlivalidatorVersion()), "cell 0 2, wrap");
        panel.add(new JLabel(UiText.get("dialog.about.java") + " " + System.getProperty("java.version")), "cell 0 3, wrap");

        panel.add(new JLabel("\u00a9 2026 INTERLIS Community"), "cell 0 4, wrap");

        JButton okButton = new JButton("OK");
        okButton.addActionListener(e -> dispose());
        panel.add(okButton, "cell 0 5, align center");

        setContentPane(panel);
        pack();
        setLocationRelativeTo(getOwner());
        setResizable(false);
    }

    private String getAppVersion() {
        return "0.1.0-SNAPSHOT";
    }

    private String getIlivalidatorVersion() {
        // Try to read version from ilivalidator's Version.properties
        try (InputStream is = getClass().getResourceAsStream("/org/interlis2/validator/Version.properties")) {
            if (is != null) {
                Properties props = new Properties();
                props.load(is);
                String v = props.getProperty("version");
                if (v != null && !v.isEmpty()) {
                    return v;
                }
            }
        } catch (IOException ignored) {
            // fall through
        }
        // Fallback: try to infer from package
        try {
            Package pkg = org.interlis2.validator.Validator.class.getPackage();
            if (pkg != null && pkg.getImplementationVersion() != null) {
                return pkg.getImplementationVersion();
            }
        } catch (Exception ignored) {
            // fall through
        }
        return "unknown";
    }
}
