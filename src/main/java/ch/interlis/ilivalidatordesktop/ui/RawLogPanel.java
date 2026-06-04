package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;

/**
 * Panel displaying raw log text with export, copy and clear capability.
 * Horizontal scrolling is allowed for raw log output.
 */
public class RawLogPanel extends JPanel {

    private final JTextArea logArea;

    public RawLogPanel() {
        super(new MigLayout("insets 4, fill, wrap", "[grow]", "[grow][]"));

        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        // Raw log should NOT wrap – allow horizontal scroll for long lines
        logArea.setLineWrap(false);

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        add(scroll, "cell 0 0, grow");

        // Bottom action bar
        JPanel bottomBar = new JPanel(new MigLayout("insets 4 0 0 0, fillx", "[][][grow]", "[]"));

        JButton copyButton = new JButton(UiText.get("button.copyToClipboard"));
        copyButton.addActionListener(e -> copyToClipboard());
        bottomBar.add(copyButton, "cell 0 0");

        JButton clearButton = new JButton(UiText.get("button.clear"));
        clearButton.addActionListener(e -> clear());
        bottomBar.add(clearButton, "cell 1 0");

        JButton exportButton = new JButton(UiText.get("button.exportLog"));
        exportButton.addActionListener(e -> exportLog());
        bottomBar.add(exportButton, "cell 2 0, align right");

        add(bottomBar, "cell 0 1, growx");
    }

    public void setLog(String text) {
        logArea.setText(text != null ? text : "");
        logArea.setCaretPosition(0);
    }

    public void clear() {
        logArea.setText("");
    }

    private void copyToClipboard() {
        String text = logArea.getText();
        if (text != null && !text.isEmpty()) {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(text), null);
        }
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
