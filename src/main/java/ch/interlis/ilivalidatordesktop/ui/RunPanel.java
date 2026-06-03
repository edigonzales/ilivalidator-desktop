package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;

/**
 * Panel containing the validate button and options toggle.
 */
public class RunPanel extends JPanel {

    private final JButton validateButton;

    public RunPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx", "[grow][][]", "[]"));

        validateButton = new JButton(UiText.get("button.validate"));
        validateButton.putClientProperty("JButton.buttonType", "default"); // FlatLaf accent button style
        add(validateButton, "cell 0 0");

        JButton optionsButton = new JButton(UiText.get("button.showOptions"));
        optionsButton.setEnabled(false); // Phase 2+
        add(optionsButton, "cell 1 0");

        JButton resetButton = new JButton(UiText.get("button.resetOptions"));
        resetButton.setEnabled(false); // Phase 2+
        add(resetButton, "cell 2 0");
    }

    public JButton getValidateButton() {
        return validateButton;
    }
}
