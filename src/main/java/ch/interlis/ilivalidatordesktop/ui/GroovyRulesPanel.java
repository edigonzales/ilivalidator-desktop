package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.config.AppPreferences;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.nio.file.Path;

/**
 * Compact panel for selecting a Groovy validation rules file.
 *
 * <p>Phase 5 minimal integration: single file selection with browse button.
 * Follows the same pattern as {@link ProfilePanel}.</p>
 */
public class GroovyRulesPanel extends JPanel {

    private final JTextField ruleFileField = new JTextField(30);
    private final JButton chooseButton = new JButton(UiText.get("groovy.choose"));

    public GroovyRulesPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx, wrap",
            "[][grow][]",
            "[][]"));
        initialize();
        addRuleRow();
        chooseButton.addActionListener(e -> chooseRuleFile());
    }

    private void initialize() {
        JLabel title = new JLabel(UiText.get("groovy.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0, span 3");
    }

    private void addRuleRow() {
        ruleFileField.setEditable(false);
        add(ruleFileField, "cell 1 1, growx");
        add(chooseButton, "cell 2 1");
    }

    private void chooseRuleFile() {
        JFileChooser chooser = new JFileChooser();
        String lastDir = AppPreferences.getLastDirectory();
        if (!lastDir.isBlank()) {
            chooser.setCurrentDirectory(new File(lastDir));
        }
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Groovy (*.groovy)", "groovy"
        ));
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            String path = chooser.getSelectedFile().getAbsolutePath();
            ruleFileField.setText(path);
            AppPreferences.saveLastDirectory(chooser.getCurrentDirectory().getAbsolutePath());
            AppPreferences.saveLastRuleFile(path);
        }
    }

    public Path getRuleFilePath() {
        String text = ruleFileField.getText().trim();
        return text.isEmpty() ? null : Path.of(text);
    }

    public void setRuleFilePath(String path) {
        ruleFileField.setText(path != null ? path : "");
    }

    public void clear() {
        ruleFileField.setText("");
    }

    public boolean isEmpty() {
        return ruleFileField.getText().trim().isEmpty();
    }
}
