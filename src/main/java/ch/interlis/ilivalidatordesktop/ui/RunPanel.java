package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;

/**
 * Panel containing the validate button and options toggle.
 */
public class RunPanel extends JPanel {

    private final JButton validateButton;
    private final JButton showOptionsButton;
    private final JButton resetButton;

    public RunPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx", "[grow][][]", "[]"));

        validateButton = new JButton(UiText.get("button.validate"));
        validateButton.putClientProperty("JButton.buttonType", "default"); // FlatLaf accent
        add(validateButton, "cell 0 0");

        showOptionsButton = new JButton(UiText.get("button.showOptions"));
        add(showOptionsButton, "cell 1 0");

        resetButton = new JButton(UiText.get("button.resetOptions"));
        resetButton.setEnabled(false); // Phase 4+
        add(resetButton, "cell 2 0");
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
}
