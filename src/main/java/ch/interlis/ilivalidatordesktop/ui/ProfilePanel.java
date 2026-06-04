package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.config.AppPreferences;
import ch.interlis.ilivalidatordesktop.config.ProfileRepository;
import ch.interlis.ilivalidatordesktop.config.ValidationProfile;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * Panel for choosing validation profile / configuration files.
 * Pure UI: delegates all business logic (load/save/delete/duplicate)
 * to the registered {@link ProfileListener}.
 *
 * <p>Clean separation of concepts:</p>
 * <ul>
 *   <li><b>Arbeitsprofil</b> – GUI work profile (saved locally as JSON)</li>
 *   <li><b>Validierungs-Konfig.</b> – maps to {@code --config}</li>
 *   <li><b>Meta-Konfiguration</b> – maps to {@code --metaConfig}</li>
 *   <li><b>Modellnamen</b> – maps to {@code --models}</li>
 * </ul>
 */
public class ProfilePanel extends JPanel {

    /**
     * Listener for profile-related actions originated in this panel.
     */
    public interface ProfileListener {
        /**
         * User selected a profile from the combo box or the load menu.
         * The complete profile object is provided; the listener should
         * load it into the application state.
         */
        void onProfileSelected(ValidationProfile profile);

        /**
         * User requested to save the current application state as a new profile.
         * The listener should show a save dialog and persist the profile.
         */
        void onSaveProfileRequested();

        /**
         * User requested to reset the current profile fields to empty.
         */
        void onResetProfileRequested();
    }

    private final JComboBox<String> profileCombo;
    private final JTextField configField = new JTextField(30);
    private final JTextField metaConfigField = new JTextField(30);
    private final JTextField modelsField = new JTextField(30);

    private ProfileListener listener;

    public ProfilePanel() {
        super(new MigLayout("insets 8 8 8 8, fillx, wrap",
            "[][grow][]",
            "[][][][][][]"));
        initialize();
        profileCombo = new JComboBox<>();
        refreshProfileList();
        addProfileRow();
        addConfigRows();
    }

    public void setProfileListener(ProfileListener listener) {
        this.listener = listener;
    }

    private void initialize() {
        JLabel title = new JLabel(UiText.get("profile.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0, span 3");
    }

    private void addProfileRow() {
        add(new JLabel(UiText.get("profile.workProfile")), "cell 0 1");
        add(profileCombo, "cell 1 1, growx");

        JButton profileMenuBtn = new JButton(UiText.get("button.profileMenu"));
        profileMenuBtn.addActionListener(e -> showProfileMenu(profileMenuBtn));
        add(profileMenuBtn, "cell 2 1");

        // Notify listener when user selects a profile from the combo
        profileCombo.addActionListener(e -> {
            String selected = getSelectedProfile();
            if (selected != null && listener != null) {
                ValidationProfile p = ProfileRepository.load(selected);
                if (p != null) listener.onProfileSelected(p);
            }
        });
    }

    private void addConfigRows() {
        add(new JLabel(UiText.get("profile.config")), "cell 0 3");
        configField.setEditable(false);
        add(configField, "cell 1 3, growx");
        JButton configButton = new JButton(UiText.get("button.choose"));
        configButton.addActionListener(e -> chooseFile(configField, "INI"));
        add(configButton, "cell 2 3");

        add(new JLabel(UiText.get("profile.metaconfig")), "cell 0 4");
        metaConfigField.setEditable(false);
        add(metaConfigField, "cell 1 4, growx");
        JButton metaButton = new JButton(UiText.get("button.choose"));
        metaButton.addActionListener(e -> chooseFile(metaConfigField, "INI"));
        add(metaButton, "cell 2 4");

        add(new JLabel(UiText.get("profile.models")), "cell 0 5");
        modelsField.setToolTipText(UiText.get("tooltip.models"));
        add(modelsField, "cell 1 5, growx");
    }

    private void showProfileMenu(JButton anchor) {
        JPopupMenu menu = new JPopupMenu();

        JMenuItem saveItem = new JMenuItem(UiText.get("menu.saveProfile"));
        saveItem.addActionListener(e -> {
            if (listener != null) listener.onSaveProfileRequested();
        });
        menu.add(saveItem);

        JMenuItem duplicateItem = new JMenuItem(UiText.get("menu.duplicateProfile"));
        duplicateItem.addActionListener(e -> duplicateProfile());
        menu.add(duplicateItem);

        menu.addSeparator();

        JMenuItem deleteItem = new JMenuItem(UiText.get("menu.deleteProfile"));
        deleteItem.addActionListener(e -> deleteProfile());
        menu.add(deleteItem);

        JMenuItem resetItem = new JMenuItem(UiText.get("menu.resetProfile"));
        resetItem.addActionListener(e -> {
            if (listener != null) listener.onResetProfileRequested();
        });
        menu.add(resetItem);

        menu.show(anchor, 0, anchor.getHeight());
    }

    // --- Profile operations delegated to listener where state is affected ---

    private void duplicateProfile() {
        String current = getSelectedProfile();
        if (current == null) {
            JOptionPane.showMessageDialog(this,
                UiText.get("profile.selectFirst"),
                UiText.get("error.title"),
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        String newName = JOptionPane.showInputDialog(this,
            UiText.get("profile.duplicatePrompt"),
            current + " " + UiText.get("profile.copySuffix"));
        if (newName == null || newName.isBlank()) return;
        ValidationProfile p = ProfileRepository.load(current);
        if (p != null) {
            p.setName(newName.trim());
            try {
                ProfileRepository.save(p);
                refreshProfileList();
                profileCombo.setSelectedItem(newName.trim());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                    UiText.get("error.saveProfile") + ": " + ex.getMessage(),
                    UiText.get("error.title"),
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteProfile() {
        String current = getSelectedProfile();
        if (current == null) {
            JOptionPane.showMessageDialog(this,
                UiText.get("profile.selectFirst"),
                UiText.get("error.title"),
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
            UiText.get("profile.deleteConfirm") + " \"" + current + "\"?",
            UiText.get("profile.deleteTitle"),
            JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            ProfileRepository.delete(current);
            refreshProfileList();
        }
    }

    // --- File chooser ---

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

    // --- Getters / Setters ---

    public String getConfigFile() { return configField.getText().trim(); }
    public String getMetaConfigFile() { return metaConfigField.getText().trim(); }
    public String getModels() { return modelsField.getText().trim(); }

    public void setConfigFile(String path) { configField.setText(path != null ? path : ""); }
    public void setMetaConfigFile(String path) { metaConfigField.setText(path != null ? path : ""); }
    public void setModels(String models) { modelsField.setText(models != null ? models : ""); }

    // --- Profile UI helpers ---

    public void refreshProfileList() {
        if (profileCombo == null) return;
        Object previous = profileCombo.getSelectedItem();
        profileCombo.removeAllItems();
        profileCombo.addItem("-- " + UiText.get("profile.select") + " --");
        for (String name : ProfileRepository.list()) {
            profileCombo.addItem(name);
        }
        if (previous != null) {
            profileCombo.setSelectedItem(previous);
        }
    }

    public JComboBox<String> getProfileCombo() { return profileCombo; }

    public String getSelectedProfile() {
        if (profileCombo == null || profileCombo.getSelectedIndex() <= 0) return null;
        return (String) profileCombo.getSelectedItem();
    }

    /**
     * Populates this panel from a loaded profile (fields visible in this panel only).
     * Does NOT touch advanced options – those are handled by the listener.
     */
    public void applyProfile(ValidationProfile profile) {
        setConfigFile(profile.getConfigFile());
        setMetaConfigFile(profile.getMetaConfigFile());
        setModels(profile.getModelNames() != null ? String.join(";", profile.getModelNames()) : "");
        if (profile.getName() != null) {
            profileCombo.setSelectedItem(profile.getName());
        }
    }
}
