package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import com.formdev.flatlaf.FlatClientProperties;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;

/**
 * Card "3. Validierung" with primary validate button and secondary actions.
 */
public class ValidationPanel extends JPanel {

    private final JButton validateButton;
    private final JButton optionsButton;
    private final JLabel optionsSummaryLabel;

    private boolean running = false;
    private boolean filesAvailable = false;

    public ValidationPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx", "[][grow][]", "[][]"));

        JLabel title = new JLabel(UiText.get("validation.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0, span 3");

        // Primary button
        validateButton = new JButton(UiText.get("button.validate"));
        validateButton.setFont(validateButton.getFont().deriveFont(Font.BOLD, 14f));
        // Style applied dynamically; initially disabled
        validateButton.setEnabled(false);
        add(validateButton, "cell 0 1");

        // Options summary
        optionsSummaryLabel = new JLabel(UiText.get("validation.optionsSummaryDefault"));
        optionsSummaryLabel.setEnabled(false);
        add(optionsSummaryLabel, "cell 1 1, growx");

        // Secondary button
        optionsButton = new JButton(UiText.get("button.showOptions"));
        add(optionsButton, "cell 2 1");
    }

    public JButton getValidateButton() { return validateButton; }
    public JButton getOptionsButton() { return optionsButton; }

    public void setFilesAvailable(boolean available) {
        this.filesAvailable = available;
        updateButtonStates();
    }

    public void setRunning(boolean running) {
        this.running = running;
        if (running) {
            validateButton.setText(UiText.get("button.cancelValidation"));
        } else {
            validateButton.setText(UiText.get("button.validate"));
        }
        updateButtonStates();
    }

    public boolean isRunning() {
        return running;
    }

    private void updateButtonStates() {
        boolean canAct = filesAvailable || running;
        validateButton.setEnabled(canAct);
        optionsButton.setEnabled(!running);

        if (!running && filesAvailable) {
            validateButton.putClientProperty(FlatClientProperties.STYLE,
                "background: #3A5F8A; foreground: #ffffff; borderColor: #3A5F8A;");
        } else if (running) {
            validateButton.putClientProperty(FlatClientProperties.STYLE,
                "background: #C75B4A; foreground: #ffffff; borderColor: #C75B4A;");
        } else {
            validateButton.putClientProperty(FlatClientProperties.STYLE, null);
        }

        // Dynamic default button for the containing frame
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w instanceof JFrame frame) {
            if (canAct) {
                frame.getRootPane().setDefaultButton(validateButton);
            } else if (frame.getRootPane().getDefaultButton() == validateButton) {
                frame.getRootPane().setDefaultButton(null);
            }
        }
    }

    public void setOptionsSummary(String summary) {
        optionsSummaryLabel.setText(summary);
        boolean hasCustom = !summary.equals(UiText.get("validation.optionsSummaryDefault"));
        optionsSummaryLabel.setEnabled(hasCustom);
    }
}
