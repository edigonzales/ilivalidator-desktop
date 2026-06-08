package ch.interlis.ilivalidatordesktop.ui.workshop;

import ch.interlis.ilivalidatordesktop.ui.DiagnosticsPanel;
import ch.interlis.ilivalidatordesktop.util.UiText;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import groovy.console.ui.ConsoleTextEditor;
import groovy.console.ui.text.GroovyFilter;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.List;

public class RuleWorkshopEditorPanel extends JPanel {

    private final ConsoleTextEditor editor;
    private final JTextArea outputArea;
    private final JTextArea generatedModelArea;
    private final DiagnosticsPanel diagnosticsPanel;
    private final JTabbedPane bottomTabs;
    private boolean modified = false;

    public RuleWorkshopEditorPanel() {
        super(new BorderLayout());

        // Groovy 4.x ConsoleTextEditor with syntax highlighting
        editor = new ConsoleTextEditor();
        editor.enableHighLighter(GroovyFilter.class);
        editor.setShowLineNumbers(true);
        editor.setEditable(true);
        editor.getTextEditor().setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));

        editor.getTextEditor().getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { setModified(true); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { setModified(true); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { setModified(true); }
        });

        add(editor, BorderLayout.CENTER);

        // Bottom: tabs for output, diagnostics, generated model
        bottomTabs = new JTabbedPane();

        outputArea = new JTextArea();
        outputArea.setEditable(false);
        outputArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        outputArea.setBackground(UIManager.getColor("Panel.background"));
        JScrollPane outputScroll = new JScrollPane(outputArea,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        bottomTabs.addTab(UiText.get("workshop.output"), outputScroll);

        diagnosticsPanel = new DiagnosticsPanel();
        JScrollPane diagnosticsScroll = new JScrollPane(diagnosticsPanel,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        bottomTabs.addTab(UiText.get("workshop.diagnostics"), diagnosticsScroll);

        generatedModelArea = new JTextArea();
        generatedModelArea.setEditable(false);
        generatedModelArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        generatedModelArea.setBackground(UIManager.getColor("Panel.background"));
        JScrollPane modelScroll = new JScrollPane(generatedModelArea,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        bottomTabs.addTab(UiText.get("workshop.generatedModel"), modelScroll);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, true);
        splitPane.setTopComponent(editor);
        splitPane.setBottomComponent(bottomTabs);
        splitPane.setResizeWeight(0.7);
        splitPane.setDividerSize(3);
        add(splitPane, BorderLayout.CENTER);
    }

    public ConsoleTextEditor getEditor() {
        return editor;
    }

    public String getText() {
        return editor.getTextEditor().getText();
    }

    public void setText(String text) {
        editor.getTextEditor().setText(text);
        setModified(false);
    }

    public boolean isModified() {
        return modified;
    }

    public void setModified(boolean modified) {
        this.modified = modified;
    }

    public void clearOutput() {
        outputArea.setText("");
    }

    public void appendOutput(String text) {
        outputArea.append(text);
        if (!text.endsWith("\n")) {
            outputArea.append("\n");
        }
    }

    public void showGeneratedModel(String iliContent) {
        generatedModelArea.setText(iliContent);
        bottomTabs.setSelectedIndex(2);
    }

    public void showDiagnostics(List<RuleCompilationResult.Diagnostic> diagnostics, List<Path> sourceFiles) {
        diagnosticsPanel.setDiagnostics(diagnostics, sourceFiles);
        if (diagnostics != null && !diagnostics.isEmpty()) {
            bottomTabs.setSelectedIndex(1);
        }
    }

    public void clearDiagnostics() {
        diagnosticsPanel.clear();
    }

    public void selectOutputTab() {
        bottomTabs.setSelectedIndex(0);
    }

    public void grabFocus() {
        editor.getTextEditor().requestFocusInWindow();
    }
}
