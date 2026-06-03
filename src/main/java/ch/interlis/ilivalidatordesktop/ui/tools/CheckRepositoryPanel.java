package ch.interlis.ilivalidatordesktop.ui.tools;

import ch.interlis.ilivalidatordesktop.core.ProcessRunner;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;

/**
 * Panel for checking repository data (--check-repo-data).
 */
public class CheckRepositoryPanel extends JPanel {

    private final JTextField urlField = new JTextField(30);
    private final JTextArea resultArea = new JTextArea();
    private SwingWorker<ProcessRunner.Result, String> worker;

    public CheckRepositoryPanel() {
        super(new MigLayout("insets 8, fill, wrap", "[grow]", "[][][grow][]"));
        initialize();
    }

    private void initialize() {
        JLabel title = new JLabel(UiText.get("tool.checkRepo"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0");

        JPanel inputPanel = new JPanel(new MigLayout("fillx", "[][grow][]", "[]"));
        inputPanel.add(new JLabel("URL/Ordner:"), "cell 0 0");
        urlField.setToolTipText("http://models.interlis.ch/ oder lokaler Ordner");
        inputPanel.add(urlField, "cell 1 0, growx");

        JButton runButton = new JButton(UiText.get("button.run"));
        runButton.addActionListener(e -> runCheck());
        inputPanel.add(runButton, "cell 2 0");
        add(inputPanel, "cell 0 1, growx");

        resultArea.setEditable(false);
        resultArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(resultArea);
        scroll.setPreferredSize(new Dimension(400, 300));
        add(scroll, "cell 0 2, grow");

        JButton clearButton = new JButton(UiText.get("button.clear"));
        clearButton.addActionListener(e -> resultArea.setText(""));
        add(clearButton, "cell 0 3, align right");
    }

    private void runCheck() {
        String url = urlField.getText().trim();
        if (url.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                UiText.get("error.noUrl"), UiText.get("error.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (worker != null && !worker.isDone()) {
            JOptionPane.showMessageDialog(this,
                "L\u00e4uft bereits\u2026", UiText.get("error.title"), JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        resultArea.setText("Pr\u00fcfung gestartet\u2026\n");

        worker = new SwingWorker<>() {
            @Override
            protected ProcessRunner.Result doInBackground() {
                return ProcessRunner.run("--check-repo-data", url);
            }

            @Override
            protected void done() {
                try {
                    ProcessRunner.Result result = get();
                    resultArea.append("\n");
                    resultArea.append(result.combined());
                    resultArea.append("\nExit-Code: " + result.exitCode() + "\n");
                    if (result.isSuccess()) {
                        resultArea.append("\u2713 OK\n");
                    } else {
                        resultArea.append("\u2717 Fehlgeschlagen\n");
                    }
                } catch (Exception e) {
                    resultArea.append("\nFehler: " + e.getMessage() + "\n");
                }
                resultArea.setCaretPosition(0);
            }
        };
        worker.execute();
    }
}
