package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Panel displaying validation results: status banner and tabbed content.
 * Tabs: Overview | Messages | Raw Log.
 */
public class ResultPanel extends JPanel {

    private final JLabel statusLabel;
    private final JTabbedPane tabbedPane;
    private final OverviewPanel overviewPanel;
    private final MessagesTablePanel messagesPanel;
    private final RawLogPanel rawLogPanel;

    public ResultPanel() {
        super(new MigLayout("insets 8 8 8 8, fill, wrap", "[grow]", "[][][grow]"));

        // --- Status banner ---
        statusLabel = new JLabel(UiText.get("result.placeholder"));
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 14f));
        statusLabel.setOpaque(true);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        statusLabel.setBackground(UIManager.getColor("Panel.background"));
        add(statusLabel, "cell 0 0, growx");

        // --- Tabbed results ---
        tabbedPane = new JTabbedPane();
        overviewPanel = new OverviewPanel();
        messagesPanel = new MessagesTablePanel();
        rawLogPanel = new RawLogPanel();

        tabbedPane.addTab(UiText.get("tab.overview"), overviewPanel);
        tabbedPane.addTab(UiText.get("tab.messages"), messagesPanel);
        tabbedPane.addTab(UiText.get("tab.rawlog"), rawLogPanel);

        add(tabbedPane, "cell 0 2, grow");
    }

    public void setRunning() {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("\u23f3 " + UiText.get("status.running"));
            statusLabel.setForeground(UIManager.getColor("Label.foreground"));
            statusLabel.setBackground(UIManager.getColor("Panel.background"));
            overviewPanel.setRunning();
            messagesPanel.clear();
            rawLogPanel.clear();
            tabbedPane.setSelectedIndex(0); // Show overview while running
        });
    }

    public void setResult(ValidationRunResult result) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = result.finishedAt().atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

            long errors = result.messages().stream().filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.ERROR).count();
            long warnings = result.messages().stream().filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.WARNING).count();

            if (result.ok()) {
                statusLabel.setText("\u2713 " + UiText.get("status.success")
                    + " | " + errors + " Fehler, " + warnings + " Warnungen"
                    + " | " + formatDuration(result.duration().toMillis())
                    + " | " + timestamp);
                statusLabel.setForeground(new Color(0x2E7D32)); // green
                statusLabel.setBackground(new Color(0xE8F5E9));
            } else {
                statusLabel.setText("\u2717 " + UiText.get("status.failed")
                    + " | " + errors + " Fehler, " + warnings + " Warnungen"
                    + " | " + formatDuration(result.duration().toMillis())
                    + " | " + timestamp);
                statusLabel.setForeground(new Color(0xC62828)); // red
                statusLabel.setBackground(new Color(0xFFEBEE));
            }

            overviewPanel.setResult(result);
            messagesPanel.setMessages(result.messages());
            rawLogPanel.setLog(result.rawLog());
            tabbedPane.setSelectedIndex(0); // Overview first
        });
    }

    public void setError(String message) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("\u26a0 Fehler: " + message);
            statusLabel.setForeground(Color.WHITE);
            statusLabel.setBackground(new Color(0xD32F2F));
            overviewPanel.clear();
            messagesPanel.clear();
            rawLogPanel.clear();
        });
    }

    private String formatDuration(long millis) {
        if (millis < 1000) return millis + " ms";
        return String.format("%.1f s", millis / 1000.0);
    }
}
