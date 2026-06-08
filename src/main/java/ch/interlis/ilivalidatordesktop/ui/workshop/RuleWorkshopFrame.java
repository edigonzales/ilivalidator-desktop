package ch.interlis.ilivalidatordesktop.ui.workshop;

import ch.interlis.ilivalidatordesktop.validation.groovy.engine.GeneratedModelResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleSet;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleTestResult;
import ch.interlis.ilivalidatordesktop.util.UiText;
import com.formdev.flatlaf.FlatClientProperties;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class RuleWorkshopFrame extends JFrame {

    private final RuleWorkshopEditorPanel editorPanel;
    private final RuleWorkshopController controller;
    private Path currentFile;
    private boolean isNew = true;

    public RuleWorkshopFrame() {
        this(null);
    }

    public RuleWorkshopFrame(Path initialFile) {
        super(UiText.get("workshop.title"));
        controller = new RuleWorkshopController();
        editorPanel = new RuleWorkshopEditorPanel();

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                doClose();
            }
        });

        buildMenuBar();
        buildToolbar();

        add(editorPanel, BorderLayout.CENTER);

        registerKeyboardShortcuts();

        setMinimumSize(new Dimension(700, 500));
        setSize(new Dimension(900, 650));
        setLocationRelativeTo(null);

        if (initialFile != null && Files.isRegularFile(initialFile)) {
            loadFile(initialFile);
        } else {
            editorPanel.setText("");
            currentFile = null;
            isNew = true;
            updateTitle();
        }
    }

    private void buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu(UiText.get("menu.file"));

        JMenuItem newItem = new JMenuItem(UiText.get("workshop.new"));
        newItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        newItem.addActionListener(e -> doNew());
        fileMenu.add(newItem);

        JMenuItem openItem = new JMenuItem(UiText.get("workshop.open"));
        openItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        openItem.addActionListener(e -> doOpen());
        fileMenu.add(openItem);

        fileMenu.addSeparator();

        JMenuItem saveItem = new JMenuItem(UiText.get("workshop.save"));
        saveItem.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()));
        saveItem.addActionListener(e -> doSave());
        fileMenu.add(saveItem);

        JMenuItem saveAsItem = new JMenuItem(UiText.get("workshop.saveAs"));
        saveAsItem.addActionListener(e -> doSaveAs());
        fileMenu.add(saveAsItem);

        fileMenu.addSeparator();

        JMenuItem closeItem = new JMenuItem(UiText.get("menu.quit"));
        closeItem.addActionListener(e -> doClose());
        fileMenu.add(closeItem);

        menuBar.add(fileMenu);
        setJMenuBar(menuBar);
    }

    private void buildToolbar() {
        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);

        JButton newButton = new JButton(UiText.get("workshop.new"));
        JButton openButton = new JButton(UiText.get("workshop.open"));
        JButton saveButton = new JButton(UiText.get("workshop.save"));
        JButton compileButton = new JButton(UiText.get("workshop.compile"));
        JButton testButton = new JButton(UiText.get("workshop.test"));
        JButton modelButton = new JButton(UiText.get("workshop.showModel"));

        newButton.addActionListener(e -> doNew());
        openButton.addActionListener(e -> doOpen());
        saveButton.addActionListener(e -> doSave());
        compileButton.addActionListener(e -> doCompile());
        testButton.addActionListener(e -> doTest());
        modelButton.addActionListener(e -> doShowModel());

        toolbar.add(newButton);
        toolbar.add(openButton);
        toolbar.add(saveButton);
        toolbar.addSeparator();
        toolbar.add(compileButton);
        toolbar.add(testButton);
        toolbar.add(modelButton);

        add(toolbar, BorderLayout.NORTH);
    }

    private void registerKeyboardShortcuts() {
        JRootPane rootPane = getRootPane();

        rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
        rootPane.getActionMap().put("cancel", new AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) { doClose(); }
        });
    }

    // --- File actions ---

    private void doNew() {
        if (!checkUnsavedChanges()) return;
        editorPanel.setText("");
        currentFile = null;
        isNew = true;
        updateTitle();
        editorPanel.clearOutput();
        editorPanel.clearDiagnostics();
    }

    private void doOpen() {
        if (!checkUnsavedChanges()) return;
        JFileChooser chooser = createFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            loadFile(chooser.getSelectedFile().toPath());
        }
    }

    private void loadFile(Path file) {
        try {
            String content = Files.readString(file, StandardCharsets.UTF_8);
            editorPanel.setText(content);
            currentFile = file.toAbsolutePath();
            isNew = false;
            updateTitle();
            editorPanel.clearOutput();
            editorPanel.clearDiagnostics();
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                UiText.get("error.cannotOpenFile") + ": " + ex.getMessage(),
                UiText.get("error.title"),
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void doSave() {
        if (currentFile == null) {
            doSaveAs();
            return;
        }
        saveToFile(currentFile);
    }

    private void doSaveAs() {
        JFileChooser chooser = createFileChooser();
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            Path file = chooser.getSelectedFile().toPath();
            if (!file.getFileName().toString().endsWith(".groovy")) {
                file = file.resolveSibling(file.getFileName().toString() + ".groovy");
            }
            saveToFile(file);
        }
    }

    private void saveToFile(Path file) {
        try {
            Files.writeString(file, editorPanel.getText(), StandardCharsets.UTF_8);
            currentFile = file.toAbsolutePath();
            isNew = false;
            editorPanel.setModified(false);
            updateTitle();
            editorPanel.appendOutput("Gespeichert: " + file);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                "Speichern fehlgeschlagen: " + ex.getMessage(),
                UiText.get("error.title"),
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean checkUnsavedChanges() {
        if (editorPanel.isModified()) {
            int result = JOptionPane.showConfirmDialog(this,
                UiText.get("workshop.unsavedPrompt"),
                UiText.get("workshop.unsavedChanges"),
                JOptionPane.YES_NO_CANCEL_OPTION);
            if (result == JOptionPane.YES_OPTION) {
                doSave();
                return !editorPanel.isModified();
            }
            return result == JOptionPane.NO_OPTION;
        }
        return true;
    }

    private void doClose() {
        if (!checkUnsavedChanges()) return;
        dispose();
    }

    // --- Workshop actions ---

    private void doCompile() {
        editorPanel.clearOutput();
        editorPanel.clearDiagnostics();
        editorPanel.selectOutputTab();

        String source = editorPanel.getText();
        if (source.isBlank()) {
            editorPanel.appendOutput("Kein Quelltext zum Kompilieren.");
            return;
        }

        String fileName = currentFile != null
            ? currentFile.getFileName().toString()
            : "untitled.groovy";

        RuleCompilationResult result = controller.compile(source, fileName);

        if (result.success()) {
            RuleSet ruleSet = result.ruleSet().orElseThrow();
            editorPanel.appendOutput(java.text.MessageFormat.format(
                UiText.get("workshop.compileSuccess"), ruleSet.size()));
        } else {
            editorPanel.appendOutput(UiText.get("workshop.compileFailed"));
            editorPanel.showDiagnostics(result.diagnostics(), currentFile != null
                ? List.of(currentFile) : List.of());
        }
    }

    private void doTest() {
        editorPanel.clearOutput();
        editorPanel.clearDiagnostics();
        editorPanel.selectOutputTab();

        String source = editorPanel.getText();
        if (source.isBlank()) {
            editorPanel.appendOutput("Kein Quelltext zum Testen.");
            return;
        }

        String fileName = currentFile != null
            ? currentFile.getFileName().toString()
            : "untitled.groovy";

        // Compile first
        RuleCompilationResult compileResult = controller.compile(source, fileName);
        if (!compileResult.success()) {
            editorPanel.appendOutput(UiText.get("workshop.compileFailed"));
            editorPanel.showDiagnostics(compileResult.diagnostics(), currentFile != null
                ? List.of(currentFile) : List.of());
            return;
        }

        RuleSet ruleSet = compileResult.ruleSet().orElseThrow();
        if (ruleSet.isEmpty()) {
            editorPanel.appendOutput(UiText.get("workshop.noRules"));
            return;
        }

        // Select transfer file
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(UiText.get("workshop.test.selectData"));
        chooser.setFileFilter(new FileNameExtensionFilter(
            "INTERLIS Transferdateien (*.xtf, *.xml, *.itf)", "xtf", "xml", "itf"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        Path transferFile = chooser.getSelectedFile().toPath();
        editorPanel.appendOutput(UiText.get("workshop.readingData"));

        new SwingWorker<List<RuleTestResult>, Void>() {
            @Override
            protected List<RuleTestResult> doInBackground() throws Exception {
                return controller.testAgainstData(ruleSet, transferFile);
            }

            @Override
            protected void done() {
                try {
                    List<RuleTestResult> results = get();
                    long passed = results.stream().filter(RuleTestResult::isPassed).count();
                    long failed = results.stream().filter(RuleTestResult::isFailed).count();
                    long errors = results.stream().filter(RuleTestResult::hasError).count();
                    long skipped = results.stream().filter(RuleTestResult::isSkipped).count();

                    editorPanel.appendOutput("");
                    editorPanel.appendOutput(java.text.MessageFormat.format(
                        UiText.get("workshop.testResult"), results.size(), passed, failed));
                    if (errors > 0) {
                        editorPanel.appendOutput("Fehler: " + errors);
                    }
                    if (skipped > 0) {
                        editorPanel.appendOutput("Where nicht erf\u00fcllt: " + skipped);
                    }

                    editorPanel.appendOutput("");
                    editorPanel.appendOutput("=== Detailierte Ergebnisse ===");
                    for (RuleTestResult r : results) {
                        editorPanel.appendOutput(r.description());
                    }
                } catch (InterruptedException e) {
                    editorPanel.appendOutput("Test abgebrochen.");
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    editorPanel.appendOutput(UiText.get("workshop.dataReadError") + " "
                        + e.getCause().getMessage());
                }
            }
        }.execute();
    }

    private void doShowModel() {
        editorPanel.clearOutput();

        String source = editorPanel.getText();
        if (source.isBlank()) {
            editorPanel.appendOutput("Kein Quelltext vorhanden.");
            return;
        }

        String fileName = currentFile != null
            ? currentFile.getFileName().toString()
            : "untitled.groovy";

        RuleCompilationResult compileResult = controller.compile(source, fileName);
        if (!compileResult.success()) {
            editorPanel.appendOutput(UiText.get("workshop.compileFailed"));
            editorPanel.showDiagnostics(compileResult.diagnostics(), currentFile != null
                ? List.of(currentFile) : List.of());
            return;
        }

        RuleSet ruleSet = compileResult.ruleSet().orElseThrow();
        if (ruleSet.isEmpty()) {
            editorPanel.appendOutput(UiText.get("workshop.noRules"));
            return;
        }

        try {
            GeneratedModelResult generated = controller.generateModel(ruleSet);
            editorPanel.showGeneratedModel(generated.iliContent());
            editorPanel.appendOutput("Modell " + generated.modelName() + " generiert.");
            if (generated.hasWarnings()) {
                for (String w : generated.warnings()) {
                    editorPanel.appendOutput("Warnung: " + w);
                }
            }
        } catch (Exception ex) {
            editorPanel.appendOutput("Fehler bei Modellgenerierung: " + ex.getMessage());
        }
    }

    // --- Utility ---

    private JFileChooser createFileChooser() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter(
            "Groovy (*.groovy)", "groovy"));
        return chooser;
    }

    private void updateTitle() {
        String fileName = currentFile != null
            ? currentFile.getFileName().toString()
            : "Unbenannt";
        String modified = editorPanel.isModified() ? " " + UiText.get("workshop.modified") : "";
        setTitle(fileName + modified + " – " + UiText.get("workshop.title"));
    }

    @Override
    public void dispose() {
        editorPanel.clearDiagnostics();
        super.dispose();
    }

    public RuleWorkshopEditorPanel getEditorPanel() {
        return editorPanel;
    }
}
