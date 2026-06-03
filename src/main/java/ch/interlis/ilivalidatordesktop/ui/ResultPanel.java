package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Panel displaying validation results: status banner and raw log.
 */
public class ResultPanel extends JPanel {

    private final JLabel statusLabel;
    private final JTextArea rawLogArea;

    public ResultPanel() {
        super(new MigLayout("insets 8 8 8 8, fill, wrap", "[grow]", "[][][grow]"));

        // --- Status banner ---
        statusLabel = new JLabel(UiText.get("result.placeholder"));
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 14f));
        statusLabel.setOpaque(true);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        statusLabel.setBackground(UIManager.getColor("Panel.background"));
        add(statusLabel, "cell 0 0, growx");

        // --- Tab label ---
        JLabel logLabel = new JLabel(UiText.get("result.rawlog"));
        logLabel.setFont(logLabel.getFont().deriveFont(Font.BOLD, 12f));
        add(logLabel, "cell 0 1");

        // --- Raw log text area ---
        rawLogArea = new JTextArea();
        rawLogArea.setEditable(false);
        rawLogArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        rawLogArea.setLineWrap(true);
        rawLogArea.setWrapStyleWord(true);
        JScrollPane scroll = new JScrollPane(rawLogArea);
        scroll.setPreferredSize(new Dimension(400, 200));
        add(scroll, "cell 0 2, grow");
    }

    public void setRunning() {
        statusLabel.setText("\u23f3 " + UiText.get("status.running"));
        statusLabel.setForeground(UIManager.getColor("Label.foreground"));
        statusLabel.setBackground(UIManager.getColor("Panel.background"));
        rawLogArea.setText("");
    }

    public void setResult(ValidationRunResult result) {
        String timestamp = result.finishedAt().atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

        if (result.ok()) {
            statusLabel.setText("\u2713 " + UiText.get("status.success")
                + " | " + formatDuration(result.duration().toMillis())
                + " | " + timestamp);
            statusLabel.setForeground(new Color(0x2E7D32)); // green
            statusLabel.setBackground(new Color(0xE8F5E9));
        } else {
            statusLabel.setText("\u2717 " + UiText.get("status.failed")
                + " | " + formatDuration(result.duration().toMillis())
                + " | " + timestamp);
            statusLabel.setForeground(new Color(0xC62828)); // red
            statusLabel.setBackground(new Color(0xFFEBEE));
        }
        rawLogArea.setText(result.rawLog());
        rawLogArea.setCaretPosition(0);
    }

    public void setError(String message) {
        statusLabel.setText("\u26a0 Fehler: " + message);
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setBackground(new Color(0xD32F2F));
    }

    private String formatDuration(long millis) {
        if (millis < 1000) {
            return millis + " ms";
        }
        return String.format("%.1f s", millis / 1000.0);
    }
}
