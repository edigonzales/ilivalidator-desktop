package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.config.RuleFileEntry;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class GroovyRulesPanel extends JPanel {

    private final JLabel summaryLabel;
    private final JButton manageButton;
    private List<RuleFileEntry> entries = new ArrayList<>();

    public GroovyRulesPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx, wrap",
            "[grow][][]",
            "[][]"));
        initialize();
        JLabel title = new JLabel(UiText.get("groovy.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0, span 3");

        summaryLabel = new JLabel(UiText.get("groovy.dialog.none"));
        summaryLabel.setForeground(Color.GRAY);
        add(summaryLabel, "cell 1 1");

        manageButton = new JButton(UiText.get("button.manage") + " …");
        manageButton.addActionListener(e -> openManageDialog());
        add(manageButton, "cell 2 1");

        updateSummary();
    }

    private void initialize() {
        // empty
    }

    private void openManageDialog() {
        GroovyRulesDialog dialog = new GroovyRulesDialog(
            (Frame) SwingUtilities.getWindowAncestor(this),
            new ArrayList<>(entries));
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            entries = new ArrayList<>(dialog.getEntries());
            updateSummary();
        }
    }

    private void updateSummary() {
        long enabledCount = entries.stream().filter(RuleFileEntry::isEnabled).count();
        long total = entries.size();
        if (total == 0) {
            summaryLabel.setText(UiText.get("groovy.dialog.none"));
            summaryLabel.setForeground(Color.GRAY);
        } else {
            summaryLabel.setText(
                String.format(UiText.get("groovy.summary.count"), enabledCount, total));
            summaryLabel.setForeground(UIManager.getColor("Label.foreground"));
        }
        revalidate();
        repaint();
    }

    public List<RuleFileEntry> getEntries() {
        return List.copyOf(entries);
    }

    public void setEntries(List<RuleFileEntry> entries) {
        this.entries = entries != null ? new ArrayList<>(entries) : new ArrayList<>();
        updateSummary();
    }

    public void clear() {
        entries.clear();
        updateSummary();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
