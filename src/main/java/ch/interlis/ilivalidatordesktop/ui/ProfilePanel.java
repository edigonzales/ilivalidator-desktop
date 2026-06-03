package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.File;

/**
 * Panel for choosing validation profile / configuration files.
 */
public class ProfilePanel extends JPanel {

    private final JTextField configField = new JTextField(30);
    private final JTextField metaConfigField = new JTextField(30);
    private final JTextField modelsField = new JTextField(30);

    public ProfilePanel() {
        super(new MigLayout("insets 8 8 8 8, fillx, wrap", "[][grow][]", "[][][][]"));
        initialize();
    }

    private void initialize() {
        JLabel title = new JLabel(UiText.get("profile.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0, span 3");

        // Config file
        add(new JLabel(UiText.get("profile.config")), "cell 0 1");
        configField.setEditable(false);
        add(configField, "cell 1 1, growx");
        JButton configButton = new JButton(UiText.get("button.choose"));
        configButton.addActionListener(e -> chooseFile(configField, "INI"));
        add(configButton, "cell 2 1");

        // MetaConfig file
        add(new JLabel(UiText.get("profile.metaconfig")), "cell 0 2");
        metaConfigField.setEditable(false);
        add(metaConfigField, "cell 1 2, growx");
        JButton metaButton = new JButton(UiText.get("button.choose"));
        metaButton.addActionListener(e -> chooseFile(metaConfigField, "INI"));
        add(metaButton, "cell 2 2");

        // Explicit models
        add(new JLabel(UiText.get("profile.models")), "cell 0 3");
        modelsField.setToolTipText(UiText.get("tooltip.models"));
        add(modelsField, "cell 1 3, growx");
    }

    private void chooseFile(JTextField target, String description) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            description + " (*.ini)", "ini"
        ));
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    public String getConfigFile() {
        return configField.getText().trim();
    }

    public String getMetaConfigFile() {
        return metaConfigField.getText().trim();
    }

    public String getModels() {
        return modelsField.getText().trim();
    }
}
