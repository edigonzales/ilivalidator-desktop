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
 * Compact in empty state; colorful banner after validation.
 * Tab titles are updated dynamically with message counts.
 */
public class ResultPanel extends JPanel {

    private final JLabel statusLabel;
    private final JTabbedPane tabbedPane;
    private final OverviewPanel overviewPanel;
    private final MessagesTablePanel messagesPanel;
    private final RawLogPanel rawLogPanel;

    private static final int PREFERRED_HEIGHT = 260;
    private static final int MINIMUM_HEIGHT = 180;

    private static final Color COLOR_SUCCESS_FG = new Color(0x1B5E20);
    private static final Color COLOR_SUCCESS_BG = new Color(0xE8F5E9);
    private static final Color COLOR_ERROR_FG   = new Color(0xB71C1C);
    private static final Color COLOR_ERROR_BG   = new Color(0xFFEBEE);
    private static final Color COLOR_EMPTY_FG   = new Color(0x757575);
    private static final Color COLOR_EMPTY_BG   = new Color(0xFAFAFA);

    public ResultPanel() {
        super(new MigLayout("insets 8 8 8 8, fill, wrap", "[grow]", "[][grow]"));

        // --- Status banner ---
        statusLabel = new JLabel(UiText.get("result.emptyState"));
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 13f));
        statusLabel.setOpaque(true);
        statusLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 1, 0, UIManager.getColor("Component.borderColor")),
            BorderFactory.createEmptyBorder(12, 14, 12, 14)
        ));
        statusLabel.setBackground(COLOR_EMPTY_BG);
        statusLabel.setForeground(COLOR_EMPTY_FG);
        add(statusLabel, "cell 0 0, growx, wrap");

        // --- Tabbed results ---
        tabbedPane = new JTabbedPane();
        overviewPanel = new OverviewPanel();
        messagesPanel = new MessagesTablePanel();
        rawLogPanel = new RawLogPanel();

        tabbedPane.addTab(UiText.get("tab.overview"), overviewPanel);
        tabbedPane.addTab(UiText.get("tab.messages"), messagesPanel);
        tabbedPane.addTab(UiText.get("tab.rawlog"), rawLogPanel);

        add(tabbedPane, "cell 0 1, grow");

        setPreferredSize(new Dimension(100, PREFERRED_HEIGHT));
        setMinimumSize(new Dimension(100, MINIMUM_HEIGHT));
    }

    public void setRunning() {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("\u23f3 " + UiText.get("status.running"));
            statusLabel.setForeground(UIManager.getColor("Label.foreground"));
            statusLabel.setBackground(UIManager.getColor("Panel.background"));
            overviewPanel.setRunning();
            messagesPanel.clear();
            rawLogPanel.clear();
            resetTabTitles();
            tabbedPane.setSelectedIndex(0); // Show overview while running
        });
    }

    public void setResult(ValidationRunResult result) {
        SwingUtilities.invokeLater(() -> {
            String timestamp = result.finishedAt().atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

            long errors = result.messages().stream().filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.ERROR).count();
            long warnings = result.messages().stream().filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.WARNING).count();
            long infos = result.messages().stream().filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.INFO).count();
            long total = errors + warnings + infos;

            if (result.ok()) {
                statusLabel.setText(formatSuccessBanner(errors, warnings, infos,
                    formatDuration(result.duration().toMillis()), timestamp));
                statusLabel.setForeground(COLOR_SUCCESS_FG);
                statusLabel.setBackground(COLOR_SUCCESS_BG);
            } else {
                statusLabel.setText(formatErrorBanner(errors, warnings,
                    formatDuration(result.duration().toMillis()), timestamp));
                statusLabel.setForeground(COLOR_ERROR_FG);
                statusLabel.setBackground(COLOR_ERROR_BG);
            }

            overviewPanel.setResult(result);
            messagesPanel.setMessages(result.messages());
            rawLogPanel.setLog(result.rawLog());

            updateTabTitles(total);
            tabbedPane.setSelectedIndex(0); // Overview first
        });
    }

    private String formatSuccessBanner(long errors, long warnings, long infos, String duration, String timestamp) {
        StringBuilder sb = new StringBuilder();
        sb.append("\u2713 ").append(UiText.get("status.success"));
        if (errors > 0) sb.append("   ").append(errors).append(" ").append(UiText.get("severity.error"));
        if (warnings > 0) sb.append("   ").append(warnings).append(" ").append(UiText.get("severity.warning"));
        if (infos > 0) sb.append("   ").append(infos).append(" ").append(UiText.get("severity.info"));
        sb.append("   \u2022 ").append(duration);
        sb.append("   \u2022 ").append(timestamp);
        return sb.toString();
    }

    private String formatErrorBanner(long errors, long warnings, String duration, String timestamp) {
        StringBuilder sb = new StringBuilder();
        sb.append("\u2717 ").append(UiText.get("status.failed"));
        if (errors > 0) sb.append("   ").append(errors).append(" ").append(UiText.get("severity.error"));
        if (warnings > 0) sb.append("   ").append(warnings).append(" ").append(UiText.get("severity.warning"));
        sb.append("   \u2022 ").append(duration);
        sb.append("   \u2022 ").append(timestamp);
        return sb.toString();
    }

    public void setError(String message) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("\u26a0 Fehler: " + message);
            statusLabel.setForeground(Color.WHITE);
            statusLabel.setBackground(COLOR_ERROR_FG);
            overviewPanel.clear();
            messagesPanel.clear();
            rawLogPanel.clear();
            resetTabTitles();
        });
    }

    private void updateTabTitles(long messageCount) {
        tabbedPane.setTitleAt(0, UiText.get("tab.overview"));
        tabbedPane.setTitleAt(1, UiText.get("tab.messages") + " (" + messageCount + ")");
        tabbedPane.setTitleAt(2, UiText.get("tab.rawlog"));
    }

    private void resetTabTitles() {
        tabbedPane.setTitleAt(0, UiText.get("tab.overview"));
        tabbedPane.setTitleAt(1, UiText.get("tab.messages"));
        tabbedPane.setTitleAt(2, UiText.get("tab.rawlog"));
    }

    private String formatDuration(long millis) {
        if (millis < 1000) return millis + " ms";
        return String.format("%.1f s", millis / 1000.0);
    }
}
