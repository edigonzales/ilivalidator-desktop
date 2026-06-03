package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;

/**
 * Panel displaying raw log text with export capability.
 */
public class RawLogPanel extends JPanel {

    private final JTextArea logArea;

    public RawLogPanel() {
        super(new MigLayout("insets 4, fill, wrap", "[grow]", "[grow][]"));

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);

        JScrollPane scroll = new JScrollPane(logArea);
        add(scroll, "cell 0 0, grow");

        JButton exportButton = new JButton(UiText.get("button.exportLog"));
        exportButton.addActionListener(e -> exportLog());
        add(exportButton, "cell 0 1, align right");
    }

    public void setLog(String text) {
        logArea.setText(text != null ? text : "");
        logArea.setCaretPosition(0);
    }

    public void clear() {
        logArea.setText("");
    }

    private void exportLog() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("log.txt"));
        int result = chooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try {
                java.nio.file.Files.writeString(chooser.getSelectedFile().toPath(), logArea.getText());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export fehlgeschlagen: " + ex.getMessage(),
                    "Fehler", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
