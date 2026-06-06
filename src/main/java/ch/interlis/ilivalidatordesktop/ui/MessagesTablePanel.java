package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.core.Severity;
import ch.interlis.ilivalidatordesktop.core.ValidationMessage;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Tab panel displaying structured validation messages in a table.
 * Uses AUTO_RESIZE_ALL_COLUMNS and shows a friendly empty state
 * when no messages are present.
 */
public class MessagesTablePanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JLabel infoLabel;
    private final JScrollPane scrollPane;
    private final JPanel emptyPanel;
    private final JPanel contentPanel;
    private final JButton exportButton;

    private String logFilePath = "";

    private static final String[] COLUMNS = {
        UiText.get("message.type"),
        UiText.get("message.message"),
        UiText.get("message.source"),
        UiText.get("message.objectLine"),
        UiText.get("message.modelElement")
    };

    public MessagesTablePanel() {
        super(new MigLayout("insets 4, fill, wrap", "[grow]", "[][][grow][]"));

        // Info label at top
        infoLabel = new JLabel(" ");
        infoLabel.setFont(infoLabel.getFont().deriveFont(Font.ITALIC, 12f));
        infoLabel.setEnabled(false);
        infoLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 0));
        add(infoLabel, "cell 0 0, growx");

        // Create table
        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setDefaultRenderer(Object.class, new SeverityCellRenderer());

        table.getColumnModel().getColumn(0).setPreferredWidth(90);   // Typ
        table.getColumnModel().getColumn(1).setPreferredWidth(420);  // Meldung
        table.getColumnModel().getColumn(2).setPreferredWidth(150);  // Datei
        table.getColumnModel().getColumn(3).setPreferredWidth(120);  // Objekt/Zeile
        table.getColumnModel().getColumn(4).setPreferredWidth(160);  // Modell/Element

        scrollPane = new JScrollPane(table);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);

        // Empty state panel
        emptyPanel = new JPanel(new MigLayout("fill", "[center]", "[center]"));
        emptyPanel.setBackground(UIManager.getColor("Panel.background"));
        JLabel emptyStateLabel = new JLabel(UiText.get("message.emptyState"));
        emptyStateLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
        emptyStateLabel.setFont(emptyStateLabel.getFont().deriveFont(Font.PLAIN, 14f));
        emptyPanel.add(emptyStateLabel, "cell 0 0");

        // Card layout panel (like TransferFilesPanel)
        contentPanel = new JPanel(new CardLayout());
        contentPanel.add(scrollPane, "table");
        contentPanel.add(emptyPanel, "empty");
        add(contentPanel, "cell 0 2, grow, push, wmin 0");

        // Bottom action bar
        JPanel bottomBar = new JPanel(new MigLayout("insets 4 0 0 0, fillx", "[grow][]", "[]"));

        exportButton = new JButton(UiText.get("button.exportLog"));
        exportButton.setEnabled(false);
        exportButton.addActionListener(e -> exportLogFile());

        bottomBar.add(exportButton, "cell 1 0");
        add(bottomBar, "cell 0 3, growx");

        showEmptyState(true);
    }

    private void showEmptyState(boolean empty) {
        CardLayout cl = (CardLayout) contentPanel.getLayout();
        cl.show(contentPanel, empty ? "empty" : "table");
        infoLabel.setVisible(!empty);
        revalidate();
        repaint();
    }

    public void setMessages(List<ValidationMessage> messages) {
        // Defer table mutation to next EDT pulse so the parent component
        // layout (tab visibility / selection) is fully stabilised.
        // Mitigates macOS Accessibility race: getLocationOnScreen on a
        // JTable that is being repopulated while its tab is toggled.
        SwingUtilities.invokeLater(() -> {
            tableModel.setRowCount(0);
            for (ValidationMessage msg : messages) {
                tableModel.addRow(new Object[]{
                    severityToString(msg.severity()),
                    msg.message(),
                    msg.dataSource(),
                    msg.objectOrLine(),
                    msg.modelElement()
                });
            }

            long errors = messages.stream().filter(m -> m.severity() == Severity.ERROR).count();
            long warnings = messages.stream().filter(m -> m.severity() == Severity.WARNING).count();
            long infos = messages.stream().filter(m -> m.severity() == Severity.INFO).count();

            infoLabel.setText(errors + " Fehler   " + warnings + " Warnungen   " + infos + " Hinweise");
            infoLabel.setEnabled(true);

            boolean hasData = !messages.isEmpty();
            showEmptyState(!hasData);
            exportButton.setEnabled(!logFilePath.isBlank());
        });
    }

    public void setLogFilePath(String path) {
        this.logFilePath = path != null ? path : "";
        exportButton.setEnabled(!this.logFilePath.isBlank());
    }

    public void clear() {
        tableModel.setRowCount(0);
        infoLabel.setText(" ");
        infoLabel.setEnabled(false);
        logFilePath = "";
        exportButton.setEnabled(false);
        showEmptyState(true);
    }

    private String severityToString(Severity s) {
        return switch (s) {
            case ERROR -> UiText.get("severity.error");
            case WARNING -> UiText.get("severity.warning");
            case TRACE -> UiText.get("severity.trace");
            default -> UiText.get("severity.info");
        };
    }

    private void exportLogFile() {
        if (logFilePath == null || logFilePath.isBlank()) {
            JOptionPane.showMessageDialog(this,
                "Keine Logdatei vorhanden.",
                UiText.get("error.title"),
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Path src = Path.of(logFilePath);
        if (!Files.exists(src)) {
            JOptionPane.showMessageDialog(this,
                "Logdatei wurde nicht gefunden:\n" + logFilePath,
                UiText.get("error.title"),
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(src.getFileName().toFile());
        chooser.setDialogTitle(UiText.get("dialog.export.title"));
        int result = chooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try {
                Path dest = chooser.getSelectedFile().toPath();
                Files.copy(src, dest, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export fehlgeschlagen: " + ex.getMessage(),
                    "Fehler", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static class SeverityCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected && column == 0 && value != null) {
                String severity = value.toString();
                if (severity.contains(UiText.get("severity.error"))) {
                    c.setForeground(new Color(0xC62828));
                } else if (severity.contains(UiText.get("severity.warning"))) {
                    c.setForeground(new Color(0xF57C00));
                } else if (severity.contains(UiText.get("severity.trace"))) {
                    c.setForeground(Color.GRAY);
                } else {
                    c.setForeground(table.getForeground());
                }
            }
            return c;
        }
    }
}
