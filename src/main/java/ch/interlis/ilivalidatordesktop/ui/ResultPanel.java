package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.util.UiText;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Panel displaying validation results: status banner and tabbed content.
 * Compact in empty state; colorful banner after validation.
 * Tabs are hidden for successful runs and shown automatically on failure.
 */
public class ResultPanel extends JPanel {

    private final JPanel bannerPanel;
    private final JLabel statusLabel;
    private final JButton detailsToggleButton;
    private final JTabbedPane tabbedPane;
    private final OverviewPanel overviewPanel;
    private final MessagesTablePanel messagesPanel;
    private final RawLogPanel rawLogPanel;
    private final DiagnosticsPanel groovyDiagnosticsPanel;
    private final JPanel emptyPanel;

    private boolean userRequestedDetails = false;
    private String lastLogFilePath = "";

    private static final Color COLOR_SUCCESS_FG = new Color(0x1B5E20);
    private static final Color COLOR_SUCCESS_BG = new Color(0xE8F5E9);
    private static final Color COLOR_ERROR_FG   = new Color(0xB71C1C);
    private static final Color COLOR_ERROR_BG   = new Color(0xFFEBEE);
    private static final Color COLOR_EMPTY_FG   = new Color(0x757575);

    public ResultPanel() {
        super(new MigLayout("insets 0, fill, wrap, hidemode 3", "[grow]", "[][]"));
        setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0xCCCCCC)));

        bannerPanel = new JPanel(new BorderLayout());
        bannerPanel.setVisible(false);

        statusLabel = new JLabel();
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 13f));
        statusLabel.setOpaque(true);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        bannerPanel.add(statusLabel, BorderLayout.CENTER);

        detailsToggleButton = new JButton(UiText.get("button.showDetails"));
        detailsToggleButton.setFocusable(false);
        detailsToggleButton.setVisible(false);
        detailsToggleButton.addActionListener(e -> toggleDetails());
        JPanel detailBtnPanel = new JPanel(new BorderLayout());
        detailBtnPanel.setOpaque(false);
        detailBtnPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 8));
        detailBtnPanel.add(detailsToggleButton, BorderLayout.EAST);
        bannerPanel.add(detailBtnPanel, BorderLayout.EAST);

        add(bannerPanel, "cell 0 0, growx, aligny top, wrap");

        emptyPanel = new JPanel(new MigLayout("fill", "[grow]", "[top]"));
        JLabel emptyLabel = new JLabel(UiText.get("result.emptyState"));
        emptyLabel.setHorizontalAlignment(SwingConstants.CENTER);
        emptyLabel.setForeground(COLOR_EMPTY_FG);
        emptyPanel.add(emptyLabel, "cell 0 0");
        add(emptyPanel, "cell 0 1, grow, aligny top");

        tabbedPane = new JTabbedPane();
        tabbedPane.setVisible(false);
        overviewPanel = new OverviewPanel();
        messagesPanel = new MessagesTablePanel();
        rawLogPanel = new RawLogPanel();
        groovyDiagnosticsPanel = new DiagnosticsPanel();

        tabbedPane.addTab(UiText.get("tab.overview"), overviewPanel);
        tabbedPane.addTab(UiText.get("tab.messages"), messagesPanel);
        tabbedPane.addTab(UiText.get("tab.rawlog"), rawLogPanel);
        tabbedPane.addTab(UiText.get("tab.groovyDiagnostics"), groovyDiagnosticsPanel);

        add(tabbedPane, "cell 0 1, grow, aligny top");
    }

    private void toggleDetails() {
        userRequestedDetails = !userRequestedDetails;
        detailsToggleButton.setText(userRequestedDetails
            ? UiText.get("button.hideDetails")
            : UiText.get("button.showDetails"));
        tabbedPane.setVisible(userRequestedDetails);
        if (userRequestedDetails) {
            tabbedPane.setSelectedComponent(overviewPanel);
        }
        revalidate();
        repaint();
    }

    public void setRunning() {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("\u23f3 " + UiText.get("status.running"));
            statusLabel.setForeground(UIManager.getColor("Label.foreground"));
            statusLabel.setBackground(UIManager.getColor("Panel.background"));

            bannerPanel.setVisible(true);
            emptyPanel.setVisible(false);
            tabbedPane.setVisible(false);
            detailsToggleButton.setVisible(false);
            userRequestedDetails = false;

            overviewPanel.setRunning();
            messagesPanel.clear();
            rawLogPanel.clear();
            groovyDiagnosticsPanel.clear();
            resetTabTitles();
            tabbedPane.setSelectedIndex(0);
            revalidate();
            repaint();
        });
    }

    public void setLogFilePath(String path) {
        this.lastLogFilePath = path != null ? path : "";
    }

    public void setGroovyDiagnostics(List<RuleCompilationResult.Diagnostic> diagnostics) {
        SwingUtilities.invokeLater(() -> {
            groovyDiagnosticsPanel.setDiagnostics(diagnostics, List.of());
            tabbedPane.setTitleAt(3, UiText.get("tab.groovyDiagnostics")
                + " (" + diagnostics.size() + ")");
            revalidate();
            repaint();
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

            boolean validationFailed = !result.ok();

            emptyPanel.setVisible(false);
            bannerPanel.setVisible(true);

            if (!validationFailed) {
                statusLabel.setText(formatSuccessBanner(errors, warnings, infos,
                    formatDuration(result.duration().toMillis()), timestamp));
                statusLabel.setForeground(COLOR_SUCCESS_FG);
                statusLabel.setBackground(COLOR_SUCCESS_BG);

                tabbedPane.setVisible(userRequestedDetails);
                detailsToggleButton.setVisible(true);
                detailsToggleButton.setText(userRequestedDetails
                    ? UiText.get("button.hideDetails")
                    : UiText.get("button.showDetails"));
                if (userRequestedDetails) {
                    tabbedPane.setSelectedComponent(overviewPanel);
                }
            } else {
                if (errors > 0) {
                    statusLabel.setText(formatErrorBanner(errors, warnings, infos,
                        formatDuration(result.duration().toMillis()), timestamp));
                    statusLabel.setForeground(COLOR_ERROR_FG);
                    statusLabel.setBackground(COLOR_ERROR_BG);

                    tabbedPane.setVisible(true);
                    detailsToggleButton.setVisible(false);
                    tabbedPane.setSelectedComponent(messagesPanel);
                } else {
                    statusLabel.setText("\u2717 " + UiText.get("status.failed")
                        + "   " + UiText.get("result.noStructuredErrors")
                        + "   \u2022 " + formatDuration(result.duration().toMillis())
                        + "   \u2022 " + timestamp);
                    statusLabel.setForeground(COLOR_ERROR_FG);
                    statusLabel.setBackground(COLOR_ERROR_BG);

                    tabbedPane.setVisible(true);
                    detailsToggleButton.setVisible(false);
                    tabbedPane.setSelectedComponent(rawLogPanel);
                }
            }

            SwingUtilities.invokeLater(() -> {
                overviewPanel.setResult(result);
                messagesPanel.setMessages(result.messages());
                messagesPanel.setLogFilePath(lastLogFilePath);
                rawLogPanel.setLog(result.rawLog());
                updateTabTitles(total);
            });

            revalidate();
            repaint();
        });
    }

    public void setError(String message) {
        SwingUtilities.invokeLater(() -> {
            statusLabel.setText("\u26a0 Fehler: " + message);
            statusLabel.setForeground(Color.WHITE);
            statusLabel.setBackground(COLOR_ERROR_FG);

            emptyPanel.setVisible(false);
            bannerPanel.setVisible(true);
            tabbedPane.setVisible(true);
            detailsToggleButton.setVisible(false);
            tabbedPane.setSelectedComponent(rawLogPanel);

            overviewPanel.clear();
            messagesPanel.clear();
            rawLogPanel.clear();
            groovyDiagnosticsPanel.clear();
            resetTabTitles();
            revalidate();
            repaint();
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

    private String formatErrorBanner(long errors, long warnings, long infos, String duration, String timestamp) {
        StringBuilder sb = new StringBuilder();
        sb.append("\u2717 ").append(UiText.get("status.failed"));
        if (errors > 0) sb.append("   ").append(errors).append(" ").append(UiText.get("severity.error"));
        if (warnings > 0) sb.append("   ").append(warnings).append(" ").append(UiText.get("severity.warning"));
        if (infos > 0) sb.append("   ").append(infos).append(" ").append(UiText.get("severity.info"));
        sb.append("   \u2022 ").append(duration);
        sb.append("   \u2022 ").append(timestamp);
        return sb.toString();
    }

    private void updateTabTitles(long messageCount) {
        tabbedPane.setTitleAt(0, UiText.get("tab.overview"));
        tabbedPane.setTitleAt(1, UiText.get("tab.messages") + " (" + messageCount + ")");
        tabbedPane.setTitleAt(2, UiText.get("tab.rawlog"));
        tabbedPane.setTitleAt(3, UiText.get("tab.groovyDiagnostics"));
    }

    private void resetTabTitles() {
        tabbedPane.setTitleAt(0, UiText.get("tab.overview"));
        tabbedPane.setTitleAt(1, UiText.get("tab.messages"));
        tabbedPane.setTitleAt(2, UiText.get("tab.rawlog"));
        tabbedPane.setTitleAt(3, UiText.get("tab.groovyDiagnostics"));
    }

    private String formatDuration(long millis) {
        if (millis < 1000) return millis + " ms";
        return String.format("%.1f s", millis / 1000.0);
    }
}
