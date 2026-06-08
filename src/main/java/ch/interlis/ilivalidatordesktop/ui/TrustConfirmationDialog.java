package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;

public class TrustConfirmationDialog extends JDialog {

    private boolean confirmed = false;
    private boolean trust = false;
    private final JCheckBox trustCheckbox;

    public TrustConfirmationDialog(Frame owner, Path file, String contentHash) {
        super(owner, UiText.get("groovy.trust.title"), true);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        JPanel content = new JPanel(new MigLayout("insets 16, wrap, gap 8", "[grow]", "[][]"));
        setContentPane(content);

        // Warning icon + message
        JPanel headerPanel = new JPanel(new MigLayout("insets 0, gap 8"));
        JLabel iconLabel = new JLabel("\u26a0");
        iconLabel.setFont(iconLabel.getFont().deriveFont(Font.BOLD, 24f));
        iconLabel.setForeground(new Color(0xF57F17));
        headerPanel.add(iconLabel);

        JLabel messageLabel = new JLabel(
            "<html><body style='width: 380px'>" + UiText.get("groovy.trust.message") + "</body></html>");
        content.add(headerPanel, "cell 0 0");

        JPanel infoPanel = new JPanel(new MigLayout("insets 0, wrap, gap 2", "[][grow]", "[]"));
        infoPanel.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        JLabel fileLabel = new JLabel("Datei:");
        JLabel fileValue = new JLabel(file.toString());
        fileValue.setFont(fileValue.getFont().deriveFont(Font.BOLD));
        infoPanel.add(fileLabel, "cell 0 0");
        infoPanel.add(fileValue, "cell 1 0");

        JLabel hashLabel = new JLabel("SHA-256:");
        JLabel hashValue = new JLabel(contentHash != null ? contentHash.substring(0, Math.min(16, contentHash.length())) + "…" : "?");
        hashValue.setForeground(Color.GRAY);
        infoPanel.add(hashLabel, "cell 0 1");
        infoPanel.add(hashValue, "cell 1 1");

        content.add(infoPanel, "cell 0 1");

        content.add(messageLabel, "cell 0 2");

        trustCheckbox = new JCheckBox(UiText.get("groovy.trust.trustCheckbox"));
        content.add(trustCheckbox, "cell 0 3");

        // Buttons
        JPanel buttonPanel = new JPanel(new MigLayout("insets 0, gap 6", "[grow][]"));
        JButton cancelButton = new JButton(UiText.get("button.cancel"));
        cancelButton.addActionListener(e -> dispose());
        JButton executeButton = new JButton(UiText.get("groovy.trust.executeAnyway"));
        executeButton.addActionListener(e -> {
            confirmed = true;
            trust = trustCheckbox.isSelected();
            dispose();
        });
        buttonPanel.add(cancelButton, "east");
        buttonPanel.add(executeButton, "east");
        content.add(buttonPanel, "cell 0 4, growx");

        getRootPane().setDefaultButton(executeButton);

        pack();
        setSize(new Dimension(520, getHeight()));
        setMinimumSize(new Dimension(480, 300));
        setLocationRelativeTo(owner);
    }

    public boolean isConfirmed() { return confirmed; }
    public boolean isTrust() { return trust; }

    /**
     * Show the trust dialog for a file. Returns true if user confirmed execution.
     */
    public static TrustResult confirm(Frame owner, Path file, String contentHash) {
        TrustConfirmationDialog dialog = new TrustConfirmationDialog(owner, file, contentHash);
        dialog.setVisible(true);
        return new TrustResult(dialog.isConfirmed(), dialog.isTrust());
    }

    public record TrustResult(boolean confirmed, boolean trust) {}
}
