package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;

/**
 * Panel containing the validate button and options toggle.
 * Phase 4: Added save/load profile and reset buttons.
 */
public class RunPanel extends JPanel {

    private final JButton validateButton;
    private final JButton showOptionsButton;
    private final JButton resetButton;
    private final JButton saveProfileButton;
    private final JButton loadProfileButton;

    public RunPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx", "[grow][][][][]", "[]"));

        validateButton = new JButton(UiText.get("button.validate"));
        validateButton.putClientProperty("JButton.buttonType", "default");
        add(validateButton, "cell 0 0");

        showOptionsButton = new JButton(UiText.get("button.showOptions"));
        add(showOptionsButton, "cell 1 0");

        resetButton = new JButton(UiText.get("button.resetOptions"));
        add(resetButton, "cell 2 0");

        saveProfileButton = new JButton(UiText.get("button.save"));
        add(saveProfileButton, "cell 3 0");

        loadProfileButton = new JButton(UiText.get("button.load"));
        add(loadProfileButton, "cell 4 0");
    }

    public JButton getValidateButton() {
        return validateButton;
    }

    public JButton getShowOptionsButton() {
        return showOptionsButton;
    }

    public JButton getResetButton() {
        return resetButton;
    }

    public JButton getSaveProfileButton() {
        return saveProfileButton;
    }

    public JButton getLoadProfileButton() {
        return loadProfileButton;
    }
}
