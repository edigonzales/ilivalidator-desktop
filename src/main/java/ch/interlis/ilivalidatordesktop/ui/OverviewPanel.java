package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Overview tab showing a structured summary of the validation run
 * as key-value labels instead of a plain text area.
 */
public class OverviewPanel extends JPanel {

    private final JLabel statusValue;
    private final JLabel errorsValue;
    private final JLabel warningsValue;
    private final JLabel infosValue;
    private final JLabel durationValue;
    private final JLabel finishedValue;
    private final JLabel filesValue;
    private final JLabel configValue;

    public OverviewPanel() {
        super(new MigLayout("insets 12 12 12 12, fillx, wrap",
            "[][grow]",
            "[][][][][][][][][grow]"));

        add(makeLabel(UiText.get("overview.status")),     "cell 0 0");
        statusValue   = makeValue(""); add(statusValue,   "cell 1 0, growx");

        add(makeLabel(UiText.get("overview.errors")),     "cell 0 1");
        errorsValue   = makeValue(""); add(errorsValue,   "cell 1 1, growx");

        add(makeLabel(UiText.get("overview.warnings")),   "cell 0 2");
        warningsValue = makeValue(""); add(warningsValue, "cell 1 2, growx");

        add(makeLabel(UiText.get("overview.infos")),      "cell 0 3");
        infosValue    = makeValue(""); add(infosValue,    "cell 1 3, growx");

        add(makeLabel(UiText.get("overview.duration")),   "cell 0 4");
        durationValue = makeValue(""); add(durationValue, "cell 1 4, growx");

        add(makeLabel(UiText.get("overview.finished")),   "cell 0 5");
        finishedValue = makeValue(""); add(finishedValue, "cell 1 5, growx");

        add(makeLabel(UiText.get("overview.files")),      "cell 0 6");
        filesValue    = makeValue(""); add(filesValue,    "cell 1 6, growx");

        add(makeLabel(UiText.get("overview.config")),     "cell 0 7");
        configValue   = makeValue(""); add(configValue,   "cell 1 7, growx");

        // Spacer that pushes everything to the top
        add(Box.createVerticalGlue(), "cell 0 8, span 2, grow");

        clear();
    }

    private JLabel makeLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        label.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 12));
        return label;
    }

    private JLabel makeValue(String text) {
        JLabel label = new JLabel(text);
        label.setBorder(BorderFactory.createEmptyBorder(2, 0, 2, 0));
        return label;
    }

    public void setResult(ValidationRunResult result) {
        String status = result.ok()
            ? UiText.get("status.success")
            : UiText.get("status.failed");
        statusValue.setText(status);
        statusValue.setForeground(result.ok() ? new Color(0x2E7D32) : new Color(0xC62828));

        long errors = result.messages().stream()
            .filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.ERROR).count();
        long warnings = result.messages().stream()
            .filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.WARNING).count();
        long infos = result.messages().stream()
            .filter(m -> m.severity() == ch.interlis.ilivalidatordesktop.core.Severity.INFO).count();

        errorsValue.setText(String.valueOf(errors));
        errorsValue.setForeground(errors > 0 ? new Color(0xC62828) : null);

        warningsValue.setText(String.valueOf(warnings));
        warningsValue.setForeground(warnings > 0 ? new Color(0xF57C00) : null);

        infosValue.setText(String.valueOf(infos));

        durationValue.setText(formatDuration(result.duration().toMillis()));

        String finished = result.finishedAt().atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        finishedValue.setText(finished);

        String files = result.runMetadata().get("files");
        filesValue.setText(files != null ? files.replace("; ", ", ") : "-");

        // TODO Phase 4: show actual config/metaConfig used
        configValue.setText(UiText.get("validation.optionsSummaryDefault"));
    }

    public void setRunning() {
        statusValue.setText(UiText.get("status.running"));
        statusValue.setForeground(UIManager.getColor("Label.foreground"));
        errorsValue.setText("-");
        errorsValue.setForeground(null);
        warningsValue.setText("-");
        warningsValue.setForeground(null);
        infosValue.setText("-");
        durationValue.setText("-");
        finishedValue.setText("-");
        filesValue.setText("-");
        configValue.setText("-");
    }

    public void clear() {
        statusValue.setText(UiText.get("overview.notYet"));
        statusValue.setForeground(UIManager.getColor("Label.disabledForeground"));
        errorsValue.setText("-");
        errorsValue.setForeground(null);
        warningsValue.setText("-");
        warningsValue.setForeground(null);
        infosValue.setText("-");
        durationValue.setText("-");
        finishedValue.setText("-");
        filesValue.setText("-");
        configValue.setText("-");
    }

    private String formatDuration(long millis) {
        if (millis < 1000) return millis + " ms";
        return String.format("%.1f s", millis / 1000.0);
    }
}
