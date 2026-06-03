package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Overview tab showing summary of validation run.
 */
public class OverviewPanel extends JPanel {

    private final JTextArea overviewArea;

    public OverviewPanel() {
        super(new MigLayout("insets 8, fill, wrap", "[grow]", "[grow]"));

        overviewArea = new JTextArea();
        overviewArea.setEditable(false);
        overviewArea.setFont(new Font(Font.DIALOG, Font.PLAIN, 13));
        overviewArea.setLineWrap(true);
        overviewArea.setWrapStyleWord(true);
        overviewArea.setText(UiText.get("overview.placeholder"));

        JScrollPane scroll = new JScrollPane(overviewArea);
        add(scroll, "cell 0 0, grow");
    }

    public void setResult(ValidationRunResult result) {
        StringBuilder sb = new StringBuilder();

        String status = result.ok()
            ? UiText.get("status.success")
            : UiText.get("status.failed");
        sb.append("Status: ").append(status).append("\n\n");

        sb.append("Dateien:\n");
        String files = result.runMetadata().get("files");
        if (files != null) {
            for (String f : files.split("; ")) {
                sb.append("  \u2022 ").append(f).append("\n");
            }
        }
        sb.append("\n");

        sb.append("Dauer: ").append(formatDuration(result.duration().toMillis())).append("\n");

        String finished = result.finishedAt().atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        sb.append("Beendet: ").append(finished).append("\n\n");

        // Count messages by severity
        long errors = result.messages().stream().filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.ERROR).count();
        long warnings = result.messages().stream().filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.WARNING).count();
        long infos = result.messages().stream().filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.INFO).count();

        sb.append("Meldungen: ")
            .append(errors).append(" Fehler, ")
            .append(warnings).append(" Warnungen, ")
            .append(infos).append(" Hinweise\n");

        overviewArea.setText(sb.toString());
        overviewArea.setCaretPosition(0);
    }

    public void setRunning() {
        overviewArea.setText(UiText.get("status.running"));
    }

    public void clear() {
        overviewArea.setText(UiText.get("overview.placeholder"));
    }

    private String formatDuration(long millis) {
        if (millis < 1000) return millis + " ms";
        return String.format("%.1f s", millis / 1000.0);
    }
}
