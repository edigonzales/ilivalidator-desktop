package ch.interlis.ilivalidatordesktop.ui.tools;

import ch.interlis.ilivalidatordesktop.core.ProcessRunner;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel for updating ilidata.xml (--updateIliData).
 *
 * <p>Shows deprecated warning as per Spec 3.3.</p>
 */
public class UpdateIliDataPanel extends JPanel {

    private final JTextField ilidataField = new JTextField(30);
    private final JTextField reposField = new JTextField(30);
    private final JTextField datasetIdField = new JTextField(20);
    private final JTextField newDataField = new JTextField(30);
    private final JTextArea resultArea = new JTextArea();
    private SwingWorker<ProcessRunner.Result, String> worker;

    public UpdateIliDataPanel() {
        super(new MigLayout("insets 8, fill, wrap", "[][grow][]", "[][][][][][][][][grow][]"));
        initialize();
    }

    private void initialize() {
        // Deprecated warning
        JLabel warning = new JLabel(UiText.get("tool.deprecated"));
        warning.setFont(warning.getFont().deriveFont(Font.ITALIC));
        warning.setForeground(new Color(0xF57C00));
        add(warning, "cell 0 0, span 3, wrap");

        JLabel title = new JLabel(UiText.get("tool.updateIliData"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 1, span 3");

        // Output ilidata.xml
        add(new JLabel("--ilidata (Ausgabe):"), "cell 0 2");
        ilidataField.setToolTipText("Ausgabe-ilidata.xml");
        add(ilidataField, "cell 1 2, growx");
        JButton ilidataBtn = new JButton(UiText.get("button.choose"));
        ilidataBtn.addActionListener(e -> chooseSaveFile(ilidataField));
        add(ilidataBtn, "cell 2 2");

        // Repos
        add(new JLabel("--repos:"), "cell 0 3");
        reposField.setToolTipText("Repository-URL oder Ordner");
        add(reposField, "cell 1 3, growx");
        JButton reposBtn = new JButton(UiText.get("button.choose"));
        reposBtn.addActionListener(e -> chooseFolder(reposField));
        add(reposBtn, "cell 2 3");

        // Dataset ID
        add(new JLabel("--datasetId:"), "cell 0 4");
        add(datasetIdField, "cell 1 4, growx");

        // New data version
        add(new JLabel("Neue Datenversion (Datei):"), "cell 0 5");
        newDataField.setToolTipText("Neue Version der Daten als .xml/.xtf");
        add(newDataField, "cell 1 5, growx");
        JButton dataBtn = new JButton(UiText.get("button.choose"));
        dataBtn.addActionListener(e -> chooseFile(newDataField));
        add(dataBtn, "cell 2 5");

        // Run button
        JButton runButton = new JButton(UiText.get("button.run"));
        runButton.addActionListener(e -> runTool());
        add(runButton, "cell 0 6, span 3");

        // Result area
        resultArea.setEditable(false);
        resultArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(resultArea);
        scroll.setPreferredSize(new Dimension(400, 250));
        add(scroll, "cell 0 7, span 3, grow");

        JButton clearButton = new JButton(UiText.get("button.clear"));
        clearButton.addActionListener(e -> resultArea.setText(""));
        add(clearButton, "cell 0 8, span 3, align right");
    }

    private void runTool() {
        String ilidata = ilidataField.getText().trim();
        String repos = reposField.getText().trim();
        String datasetId = datasetIdField.getText().trim();
        String newData = newDataField.getText().trim();

        if (ilidata.isEmpty() || repos.isEmpty() || datasetId.isEmpty() || newData.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Alle Felder sind erforderlich.",
                UiText.get("error.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<String> args = new ArrayList<>();
        args.add("--updateIliData");
        args.add("--ilidata");
        args.add(ilidata);
        args.add("--repos");
        args.add(repos);
        args.add("--datasetId");
        args.add(datasetId);
        args.add(newData);

        runInBackground(args.toArray(new String[0]));
    }

    private void runInBackground(String[] args) {
        if (worker != null && !worker.isDone()) {
            JOptionPane.showMessageDialog(this,
                "L\u00e4uft bereits\u2026", UiText.get("error.title"), JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        resultArea.setText("Werkzeug gestartet\u2026\n");

        worker = new SwingWorker<>() {
            @Override
            protected ProcessRunner.Result doInBackground() {
                return ProcessRunner.run(args);
            }

            @Override
            protected void done() {
                try {
                    ProcessRunner.Result result = get();
                    resultArea.append("\n" + result.combined());
                    resultArea.append("\nExit-Code: " + result.exitCode() + "\n");
                } catch (Exception e) {
                    resultArea.append("\nFehler: " + e.getMessage() + "\n");
                }
                resultArea.setCaretPosition(0);
            }
        };
        worker.execute();
    }

    private void chooseFolder(JTextField target) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void chooseSaveFile(JTextField target) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void chooseFile(JTextField target) {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }
}
