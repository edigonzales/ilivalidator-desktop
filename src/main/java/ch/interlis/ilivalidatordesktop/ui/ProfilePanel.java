package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.config.AppPreferences;
import ch.interlis.ilivalidatordesktop.config.ValidationProfile;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.File;

/**
 * Panel for choosing validation configuration files.
 * Pure UI: delegates file-chooser business logic internally.
 *
 * <p>Fields shown:</p>
 * <ul>
 *   <li><b>Meta-Konfiguration</b> – maps to {@code --metaConfig}</li>
 *   <li><b>Validierungs-Konfiguration</b> – maps to {@code --config}</li>
 *   <li><b>Modellnamen</b> – maps to {@code --models}</li>
 * </ul>
 */
public class ProfilePanel extends JPanel {

    private final JTextField configField = new JTextField(30);
    private final JTextField metaConfigField = new JTextField(30);
    private final JTextField modelsField = new JTextField(30);

    public ProfilePanel() {
        super(new MigLayout("insets 8 8 8 8, fillx, wrap",
            "[][grow][]",
            "[][][][]"));
        initialize();
        addConfigRows();
    }

    private void initialize() {
        JLabel title = new JLabel(UiText.get("profile.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0, span 3");
    }

    private void addConfigRows() {
        add(new JLabel(UiText.get("profile.metaconfig")), "cell 0 1");
        metaConfigField.setEditable(false);
        add(metaConfigField, "cell 1 1, growx");
        JButton metaButton = new JButton(UiText.get("button.choose"));
        metaButton.addActionListener(e -> chooseFile(metaConfigField, "INI"));
        add(metaButton, "cell 2 1");

        add(new JLabel(UiText.get("profile.config")), "cell 0 2");
        configField.setEditable(false);
        add(configField, "cell 1 2, growx");
        JButton configButton = new JButton(UiText.get("button.choose"));
        configButton.addActionListener(e -> chooseFile(configField, "INI"));
        add(configButton, "cell 2 2");

        add(new JLabel(UiText.get("profile.models")), "cell 0 3");
        modelsField.setToolTipText(UiText.get("tooltip.models"));
        add(modelsField, "cell 1 3, growx");
    }

    private void chooseFile(JTextField target, String description) {
        JFileChooser chooser = new JFileChooser();
        String lastDir = AppPreferences.getLastDirectory();
        if (!lastDir.isBlank()) {
            chooser.setCurrentDirectory(new File(lastDir));
        }
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            description + " (*.ini)", "ini"
        ));
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
            AppPreferences.saveLastDirectory(chooser.getCurrentDirectory().getAbsolutePath());
        }
    }

    public String getConfigFile() { return configField.getText().trim(); }
    public String getMetaConfigFile() { return metaConfigField.getText().trim(); }
    public String getModels() { return modelsField.getText().trim(); }

    public void setConfigFile(String path) { configField.setText(path != null ? path : ""); }
    public void setMetaConfigFile(String path) { metaConfigField.setText(path != null ? path : ""); }
    public void setModels(String models) { modelsField.setText(models != null ? models : ""); }

    /**
     * Populates this panel from a loaded profile (fields visible in this panel only).
     * Does NOT touch advanced options – those are handled by the listener.
     */
    public void applyProfile(ValidationProfile profile) {
        setConfigFile(profile.getConfigFile());
        setMetaConfigFile(profile.getMetaConfigFile());
        setModels(profile.getModelNames() != null ? String.join(";", profile.getModelNames()) : "");
    }
}
