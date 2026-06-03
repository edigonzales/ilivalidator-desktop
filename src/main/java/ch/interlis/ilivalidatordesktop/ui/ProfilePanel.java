package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.config.AppPreferences;
import ch.interlis.ilivalidatordesktop.config.ProfileRepository;
import ch.interlis.ilivalidatordesktop.config.ValidationProfile;
import ch.interlis.ilivalidatordesktop.core.ValidationOptions;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Panel for choosing validation profile / configuration files.
 * Supports saving and loading profiles.
 */
public class ProfilePanel extends JPanel {

    private final JTextField configField = new JTextField(30);
    private final JTextField metaConfigField = new JTextField(30);
    private final JTextField modelsField = new JTextField(30);
    private final JComboBox<String> profileCombo;

    public ProfilePanel() {
        super(new MigLayout("insets 8 8 8 8, fillx, wrap", "[][grow][]", "[][][][]"));
        initialize();
        profileCombo = new JComboBox<>();
        refreshProfileList();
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

    public String getConfigFile() {
        return configField.getText().trim();
    }

    public String getMetaConfigFile() {
        return metaConfigField.getText().trim();
    }

    public String getModels() {
        return modelsField.getText().trim();
    }

    public void setConfigFile(String path) {
        configField.setText(path != null ? path : "");
    }

    public void setMetaConfigFile(String path) {
        metaConfigField.setText(path != null ? path : "");
    }

    public void setModels(String models) {
        modelsField.setText(models != null ? models : "");
    }

    // --- Profile save/load UI helpers ---

    public void refreshProfileList() {
        if (profileCombo == null) return;
        profileCombo.removeAllItems();
        profileCombo.addItem("-- " + UiText.get("profile.select") + " --");
        for (String name : ProfileRepository.list()) {
            profileCombo.addItem(name);
        }
    }

    public JComboBox<String> getProfileCombo() {
        return profileCombo;
    }

    public String getSelectedProfile() {
        if (profileCombo == null || profileCombo.getSelectedIndex() <= 0) return null;
        return (String) profileCombo.getSelectedItem();
    }

    /**
     * Populates this panel and the given AdvancedOptionsPanel from a loaded profile.
     */
    public void applyProfile(ValidationProfile profile, AdvancedOptionsPanel advanced) {
        setConfigFile(profile.getConfigFile());
        setMetaConfigFile(profile.getMetaConfigFile());
        setModels(profile.getModelNames() != null ? String.join(";", profile.getModelNames()) : "");

        // Advanced options
        advanced.setReferenceData(profile.getReferenceData());
        advanced.setReferenceMappings(profile.getReferenceMappings());
        advanced.setValidationScope(profile.getValidationScope());
        advanced.setAllObjectsAccessible(profile.isAllObjectsAccessible());

        advanced.setForceTypeValidation(profile.isForceTypeValidation());
        advanced.setDisableAreaValidation(profile.isDisableAreaValidation());
        advanced.setDisableConstraintValidation(profile.isDisableConstraintValidation());
        advanced.setMultiplicityOff(profile.isMultiplicityOff());
        advanced.setSinglePass(profile.isSinglePass());

        advanced.setSkipPolygonBuilding(profile.isSkipPolygonBuilding());
        advanced.setAllowItfAreaHoles(profile.isAllowItfAreaHoles());
        advanced.setSimpleBoundary(profile.isSimpleBoundary());

        advanced.setMandatoryBaskets(profile.getMandatoryBaskets());
        advanced.setOptionalBaskets(profile.getOptionalBaskets());
        advanced.setBannedBaskets(profile.getBannedBaskets());

        advanced.setRuntimeParameters(profile.getRuntimeParameters());
        advanced.setPluginFolder(profile.getPluginFolder());

        advanced.setTextLogFile(profile.getTextLogFile());
        advanced.setLogTime(profile.isLogTime());
        advanced.setXtfLogFile(profile.getXtfLogFile());
        advanced.setCsvLogFile(profile.getCsvLogFile());
        advanced.setVerbose(profile.isVerbose());
        advanced.setTrace(profile.isTrace());
    }
}
