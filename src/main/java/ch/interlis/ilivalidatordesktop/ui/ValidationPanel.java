package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;

/**
 * Card "3. Validierung" with primary validate button and secondary actions.
 */
public class ValidationPanel extends JPanel {

    private final JButton validateButton;
    private final JButton optionsButton;
    private final JButton resetButton;
    private final JButton saveProfileButton;
    private final JButton loadProfileButton;
    private final JLabel optionsSummaryLabel;

    private boolean running = false;
    private boolean filesAvailable = false;

    public ValidationPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx", "[][grow][][12px][]", "[][]"));

        JLabel title = new JLabel(UiText.get("validation.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0, span 5");

        // Primary button
        validateButton = new JButton(UiText.get("button.validate"));
        validateButton.setFont(validateButton.getFont().deriveFont(Font.BOLD, 14f));
        validateButton.putClientProperty("JButton.buttonType", "roundRect");
        validateButton.putClientProperty("FlatLaf.style",
            "background: @accentColor; foreground: #ffffff; borderColor: @accentColor;");
        validateButton.setPreferredSize(new Dimension(190, 38));
        validateButton.setMinimumSize(new Dimension(170, 36));
        validateButton.setEnabled(false);
        add(validateButton, "cell 0 1");

        // Options summary
        optionsSummaryLabel = new JLabel(UiText.get("validation.optionsSummaryDefault"));
        optionsSummaryLabel.setEnabled(false);
        add(optionsSummaryLabel, "cell 1 1, growx");

        // Secondary buttons
        optionsButton = new JButton(UiText.get("button.showOptions"));
        add(optionsButton, "cell 2 1");

        resetButton = new JButton(UiText.get("button.resetOptions"));
        add(resetButton, "cell 4 1");

        saveProfileButton = new JButton(UiText.get("button.saveProfile"));
        add(saveProfileButton, "cell 2 0");

        loadProfileButton = new JButton(UiText.get("button.loadProfile"));
        add(loadProfileButton, "cell 4 0");
    }

    public JButton getValidateButton() { return validateButton; }
    public JButton getOptionsButton() { return optionsButton; }
    public JButton getResetButton() { return resetButton; }
    public JButton getSaveProfileButton() { return saveProfileButton; }
    public JButton getLoadProfileButton() { return loadProfileButton; }

    public void setFilesAvailable(boolean available) {
        this.filesAvailable = available;
        updateButtonStates();
    }

    public void setRunning(boolean running) {
        this.running = running;
        if (running) {
            validateButton.setText(UiText.get("status.running"));
        } else {
            validateButton.setText(UiText.get("button.validate"));
        }
        updateButtonStates();
    }

    private void updateButtonStates() {
        validateButton.setEnabled(filesAvailable && !running);
        optionsButton.setEnabled(!running);
        resetButton.setEnabled(!running);
        saveProfileButton.setEnabled(!running);
        loadProfileButton.setEnabled(!running);
    }

    public void setOptionsSummary(String summary) {
        optionsSummaryLabel.setText(summary);
        boolean hasCustom = !summary.equals(UiText.get("validation.optionsSummaryDefault"));
        optionsSummaryLabel.setEnabled(hasCustom);
    }
}
