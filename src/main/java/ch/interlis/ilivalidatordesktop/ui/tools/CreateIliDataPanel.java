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
 * Panel for creating ilidata.xml (--createIliData).
 *
 * <p>Shows deprecated warning as per Spec 3.3.</p>
 */
public class CreateIliDataPanel extends JPanel {

    private final JTextField reposField = new JTextField(30);
    private final JTextField ilidataField = new JTextField(30);
    private final JTextField srcfilesField = new JTextField(30);
    private final JTextArea resultArea = new JTextArea();
    private SwingWorker<ProcessRunner.Result, String> worker;

    public CreateIliDataPanel() {
        super(new MigLayout("insets 8, fill, wrap", "[][grow][]", "[][][][][][][grow][]"));
        initialize();
    }

    private void initialize() {
        // Deprecated warning
        JLabel warning = new JLabel(UiText.get("tool.deprecated"));
        warning.setFont(warning.getFont().deriveFont(Font.ITALIC));
        warning.setForeground(new Color(0xF57C00));
        add(warning, "cell 0 0, span 3, wrap");

        JLabel title = new JLabel(UiText.get("tool.createIliData"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 1, span 3");

        // Repos
        add(new JLabel("--repos:"), "cell 0 2");
        reposField.setToolTipText("Repository-Ordner oder URL");
        add(reposField, "cell 1 2, growx");
        JButton reposBtn = new JButton(UiText.get("button.choose"));
        reposBtn.addActionListener(e -> chooseFolder(reposField));
        add(reposBtn, "cell 2 2");

        // Output ilidata.xml
        add(new JLabel("--ilidata (Ausgabe):"), "cell 0 3");
        ilidataField.setToolTipText("Ziel-ilidata.xml");
        add(ilidataField, "cell 1 3, growx");
        JButton ilidataBtn = new JButton(UiText.get("button.choose"));
        ilidataBtn.addActionListener(e -> chooseSaveFile(ilidataField));
        add(ilidataBtn, "cell 2 3");

        // Optional srcfiles
        add(new JLabel("--srcfiles (optional):"), "cell 0 4");
        add(srcfilesField, "cell 1 4, growx");
        JButton srcBtn = new JButton(UiText.get("button.choose"));
        srcBtn.addActionListener(e -> chooseFile(srcfilesField));
        add(srcBtn, "cell 2 4");

        // Run button
        JButton runButton = new JButton(UiText.get("button.run"));
        runButton.addActionListener(e -> runTool());
        add(runButton, "cell 0 5, span 3");

        // Result area
        resultArea.setEditable(false);
        resultArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(resultArea);
        scroll.setPreferredSize(new Dimension(400, 250));
        add(scroll, "cell 0 6, span 3, grow");

        JButton clearButton = new JButton(UiText.get("button.clear"));
        clearButton.addActionListener(e -> resultArea.setText(""));
        add(clearButton, "cell 0 7, span 3, align right");
    }

    private void runTool() {
        String repos = reposField.getText().trim();
        String ilidata = ilidataField.getText().trim();

        if (repos.isEmpty() || ilidata.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "--repos und --ilidata sind erforderlich.",
                UiText.get("error.title"), JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<String> args = new ArrayList<>();
        args.add("--createIliData");
        args.add("--repos");
        args.add(repos);
        args.add("--ilidata");
        args.add(ilidata);

        String srcfiles = srcfilesField.getText().trim();
        if (!srcfiles.isEmpty()) {
            args.add("--srcfiles");
            args.add(srcfiles);
        }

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
