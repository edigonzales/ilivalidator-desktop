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
    private final JButton menuButton;

    private final JPopupMenu profileMenu;
    private final JMenuItem saveItem;
    private final JMenuItem loadItem;
    private final JMenuItem resetItem;

    private boolean running = false;
    private boolean filesAvailable = false;

    public ValidationPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx", "[][grow][][]", "[][]"));

        JLabel title = new JLabel(UiText.get("validation.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0, span 4");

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

        // Secondary buttons
        optionsButton = new JButton(UiText.get("button.showOptions"));
        add(optionsButton, "cell 2 1");

        // Profile / preset menu (⋮)
        menuButton = new JButton(UiText.get("button.profileMenu"));
        profileMenu = new JPopupMenu();
        saveItem = new JMenuItem(UiText.get("menu.saveProfile"));
        loadItem = new JMenuItem(UiText.get("menu.loadProfile"));
        resetItem = new JMenuItem(UiText.get("menu.resetProfile"));
        profileMenu.add(saveItem);
        profileMenu.add(loadItem);
        profileMenu.addSeparator();
        profileMenu.add(resetItem);

        menuButton.addActionListener(e -> profileMenu.show(menuButton, 0, menuButton.getHeight()));
        add(menuButton, "cell 3 1");
    }

    public JButton getValidateButton() { return validateButton; }
    public JButton getOptionsButton() { return optionsButton; }
    public JButton getMenuButton() { return menuButton; }

    public JMenuItem getSaveProfileItem() { return saveItem; }
    public JMenuItem getLoadProfileItem() { return loadItem; }
    public JMenuItem getResetProfileItem() { return resetItem; }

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
        boolean canValidate = filesAvailable && !running;
        validateButton.setEnabled(canValidate);
        optionsButton.setEnabled(!running);
        menuButton.setEnabled(!running);

        if (canValidate) {
            validateButton.putClientProperty(FlatClientProperties.STYLE,
                "background: #3A5F8A; foreground: #ffffff; borderColor: #3A5F8A;");
        } else {
            validateButton.putClientProperty(FlatClientProperties.STYLE, null);
        }

        // Dynamic default button for the containing frame
        Window w = SwingUtilities.getWindowAncestor(this);
        if (w instanceof JFrame frame) {
            if (canValidate) {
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
