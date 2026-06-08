package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.config.RuleFileEntry;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.MultiRuleCompiler;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.GroovyRuleCompiler;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.TrustManager;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.ProjectTemplateGenerator;
import ch.interlis.ilivalidatordesktop.util.UiText;
import com.formdev.flatlaf.FlatClientProperties;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class GroovyRulesDialog extends JDialog {

    private final List<RuleFileEntry> entries;
    private RulesTableModel tableModel;
    private JTable table;
    private boolean saved = false;

    private static final Color COLOR_VALID_FG = new Color(0x2E7D32);
    private static final Color COLOR_ERROR_FG = new Color(0xB71C1C);
    private static final Color COLOR_MUTED_FG = new Color(0x9E9E9E);

    public GroovyRulesDialog(Frame owner, List<RuleFileEntry> initialEntries) {
        super(owner, UiText.get("groovy.dialog.title"), true);
        this.entries = new ArrayList<>(initialEntries);
        buildContent();
        pack();
        setMinimumSize(new Dimension(620, 400));
        setSize(new Dimension(700, 450));
        setLocationRelativeTo(owner);
    }

    private void buildContent() {
        JPanel content = new JPanel(new MigLayout("insets 12, fill, wrap", "[grow]", "[grow][]"));
        setContentPane(content);

        tableModel = new RulesTableModel(entries);
        table = new JTable(tableModel);
        table.setRowHeight(28);
        table.getColumnModel().getColumn(0).setMaxWidth(50);
        table.getColumnModel().getColumn(0).setMinWidth(50);
        table.getColumnModel().getColumn(1).setPreferredWidth(280);
        table.getColumnModel().getColumn(2).setMaxWidth(130);
        table.getColumnModel().getColumn(2).setMinWidth(130);
        table.getColumnModel().getColumn(3).setMaxWidth(60);
        table.getColumnModel().getColumn(3).setMinWidth(60);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);

        table.setDefaultRenderer(Object.class, new StatusCellRenderer());
        table.setDefaultRenderer(Boolean.class, new ActiveCellRenderer());
        table.getColumnModel().getColumn(0).setCellEditor(new DefaultCellEditor(new JCheckBox()));

        // Toggle enabled on checkbox click
        table.getModel().addTableModelListener(e -> {
            if (e.getColumn() == 0) {
                int row = e.getFirstRow();
                Boolean enabled = (Boolean) tableModel.getValueAt(row, 0);
                entries.get(row).setEnabled(enabled);
            }
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createEmptyBorder());
        content.add(tableScroll, "grow");

        // --- Bottom: action buttons ---
        JPanel bottom = new JPanel(new MigLayout("insets 0, fillx, gap 6", "[][][][grow][]", "[]"));
        bottom.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        JButton addButton = new JButton(UiText.get("groovy.dialog.add"));
        JButton removeButton = new JButton(UiText.get("groovy.dialog.remove"));
        JButton checkButton = new JButton(UiText.get("groovy.dialog.check"));
        JButton openButton = new JButton(UiText.get("groovy.dialog.openFile"));
        JButton createProjectButton = new JButton(UiText.get("button.createProject"));

        bottom.add(addButton);
        bottom.add(removeButton);
        bottom.add(checkButton);
        bottom.add(openButton);
        bottom.add(createProjectButton);

        JPanel rightButtons = new JPanel(new MigLayout("insets 0, gap 6"));
        JButton okButton = new JButton(UiText.get("button.ok"));
        JButton cancelButton = new JButton(UiText.get("button.cancel"));
        rightButtons.add(okButton);
        rightButtons.add(cancelButton);
        bottom.add(rightButtons, "east");

        content.add(bottom, "growx");

        // --- Actions ---
        addButton.addActionListener(e -> addRuleFile());
        removeButton.addActionListener(e -> removeSelected());
        checkButton.addActionListener(e -> checkSelected());
        openButton.addActionListener(e -> openSelectedFile());
        createProjectButton.addActionListener(e -> createProject());
        okButton.addActionListener(e -> { saved = true; dispose(); });
        cancelButton.addActionListener(e -> dispose());

        // Keyboard shortcuts
        content.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
        content.getActionMap().put("cancel", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { dispose(); }
        });

        // Handle Enter key on table = open file
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "openFile");
        table.getActionMap().put("openFile", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { openSelectedFile(); }
        });

        getRootPane().setDefaultButton(okButton);
    }

    private void addRuleFile() {
        JFileChooser chooser = new JFileChooser();
        String lastDir = ch.interlis.ilivalidatordesktop.config.AppPreferences.getLastDirectory();
        if (!lastDir.isBlank()) {
            chooser.setCurrentDirectory(new File(lastDir));
        }
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "Groovy (*.groovy)", "groovy"));
        chooser.setMultiSelectionEnabled(true);
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            ch.interlis.ilivalidatordesktop.config.AppPreferences
                .saveLastDirectory(chooser.getCurrentDirectory().getAbsolutePath());

            boolean added = false;
            for (File f : chooser.getSelectedFiles()) {
                String path = f.getAbsolutePath();
                if (entries.stream().noneMatch(e -> path.equals(e.getPath()))) {
                    entries.add(RuleFileEntry.of(path));
                    added = true;
                }
            }
            if (added) {
                tableModel.fireTableDataChanged();
            }
        }
    }

    private void removeSelected() {
        int[] rows = table.getSelectedRows();
        if (rows.length == 0) return;
        // Remove in reverse order
        for (int i = rows.length - 1; i >= 0; i--) {
            entries.remove(rows[i]);
        }
        tableModel.fireTableDataChanged();
    }

    private void checkSelected() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        RuleFileEntry entry = entries.get(row);
        Path path = entry.toPath();
        if (path == null || !Files.isRegularFile(path)) {
            JOptionPane.showMessageDialog(this,
                UiText.get("error.fileNotFound"),
                UiText.get("error.title"),
                JOptionPane.WARNING_MESSAGE);
            entry.setEnabled(false);
            tableModel.fireTableRowsUpdated(row, row);
            return;
        }

        GroovyRuleCompiler compiler = new GroovyRuleCompiler();
        try {
            RuleCompilationResult result = compiler.compile(path);
            if (result.success()) {
                JOptionPane.showMessageDialog(this,
                    String.format(UiText.get("groovy.check.success"),
                        path.getFileName(), result.ruleSet().orElseThrow().size()),
                    UiText.get("groovy.dialog.check"),
                    JOptionPane.INFORMATION_MESSAGE);
            } else {
                DiagnosticsPanel.show(this, result.diagnostics(), Collections.singletonList(path));
            }
        } finally {
            compiler.close();
        }
    }

    private void openSelectedFile() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        Path path = entries.get(row).toPath();
        if (path != null) {
            try {
                Desktop.getDesktop().open(path.toFile());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this,
                    UiText.get("error.cannotOpenFile") + ": " + ex.getMessage(),
                    UiText.get("error.title"),
                    JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void createProject() {
        JPanel panel = new JPanel(new MigLayout("insets 0, fillx, gap 6", "[][grow][]", "[][]"));
        panel.add(new JLabel(UiText.get("groovy.project.name")), "");
        JTextField nameField = new JTextField(UiText.get("groovy.project.defaultName"));
        panel.add(nameField, "growx, span 2");

        panel.add(new JLabel(UiText.get("groovy.project.location")), "newline");
        JTextField dirField = new JTextField(
            System.getProperty("user.home", "."));
        panel.add(dirField, "growx");
        JButton browseButton = new JButton(UiText.get("groovy.project.browse"));
        panel.add(browseButton, "");

        browseButton.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            chooser.setCurrentDirectory(new File(dirField.getText()));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                dirField.setText(chooser.getSelectedFile().getAbsolutePath());
            }
        });

        if (JOptionPane.showConfirmDialog(this, panel,
            UiText.get("groovy.project.title"),
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE)
            != JOptionPane.OK_OPTION) {
            return;
        }

        String projectName = nameField.getText().trim();
        if (projectName.isEmpty()) {
            projectName = UiText.get("groovy.project.defaultName");
        }

        Path targetDir = Path.of(dirField.getText().trim());
        try {
            List<Path> files = ProjectTemplateGenerator.createProject(targetDir, projectName);
            JOptionPane.showMessageDialog(this,
                java.text.MessageFormat.format(
                    UiText.get("groovy.project.success"),
                    targetDir.resolve(projectName)),
                UiText.get("groovy.project.title"),
                JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                UiText.get("groovy.project.error") + "\n" + ex.getMessage(),
                UiText.get("error.title"),
                JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean isSaved() { return saved; }

    public List<RuleFileEntry> getEntries() {
        return List.copyOf(entries);
    }

    // --- Table model ---

    private static class RulesTableModel extends AbstractTableModel {
        private final List<RuleFileEntry> entries;
        private final String[] columns = {
            UiText.get("groovy.column.active"),
            UiText.get("groovy.column.file"),
            UiText.get("groovy.column.status"),
            UiText.get("groovy.column.rules")
        };

        RulesTableModel(List<RuleFileEntry> entries) { this.entries = entries; }

        @Override public int getRowCount() { return entries.size(); }
        @Override public int getColumnCount() { return 4; }
        @Override public String getColumnName(int col) { return columns[col]; }

        @Override public Class<?> getColumnClass(int col) {
            return col == 0 ? Boolean.class : String.class;
        }

        @Override public boolean isCellEditable(int row, int col) { return col == 0; }

        @Override
        public Object getValueAt(int row, int col) {
            RuleFileEntry entry = entries.get(row);
            return switch (col) {
                case 0 -> entry.isEnabled();
                case 1 -> entry.getPath() != null ? Path.of(entry.getPath()).getFileName().toString() : "";
                case 2 -> getStatusText(entry);
                case 3 -> getRuleCount(entry);
                default -> "";
            };
        }

        @Override
        public void setValueAt(Object value, int row, int col) {
            if (col == 0) {
                entries.get(row).setEnabled((Boolean) value);
                fireTableCellUpdated(row, col);
                fireTableCellUpdated(row, 2);
            }
        }

        private String getStatusText(RuleFileEntry entry) {
            if (!entry.isEnabled()) return UiText.get("groovy.status.disabled");
            if (!entry.isTrusted()) return UiText.get("groovy.status.notChecked");
            return UiText.get("groovy.status.valid");
        }

        private String getRuleCount(RuleFileEntry entry) {
            return UiText.get("overview.notYet");
        }
    }

    private static class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
             boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String status = value != null ? value.toString() : "";
            if (!isSelected) {
                if (status.equals(UiText.get("groovy.status.valid"))) {
                    setForeground(COLOR_VALID_FG);
                } else if (status.equals(UiText.get("groovy.status.disabled"))) {
                    setForeground(COLOR_MUTED_FG);
                } else {
                    setForeground(COLOR_ERROR_FG);
                }
            }
            return this;
        }
    }

    private static class ActiveCellRenderer extends DefaultTableCellRenderer {
        private final JCheckBox checkBox = new JCheckBox();

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
             boolean isSelected, boolean hasFocus, int row, int column) {
            checkBox.setSelected(value != null && (Boolean) value);
            checkBox.setHorizontalAlignment(SwingConstants.CENTER);
            return checkBox;
        }
    }
}
