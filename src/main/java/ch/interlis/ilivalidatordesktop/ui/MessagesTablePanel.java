package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.core.Severity;
import ch.interlis.ilivalidatordesktop.core.ValidationMessage;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * Tab panel displaying structured validation messages in a table.
 * Uses AUTO_RESIZE_SUBSEQUENT_COLUMNS and shows a friendly empty state
 * when no messages are present.
 */
public class MessagesTablePanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JLabel infoLabel;
    private final JScrollPane scrollPane;
    private final JPanel emptyPanel;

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
        table.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
        table.setDefaultRenderer(Object.class, new SeverityCellRenderer());

        table.getColumnModel().getColumn(0).setPreferredWidth(90);   // Typ
        table.getColumnModel().getColumn(1).setPreferredWidth(420);  // Meldung
        table.getColumnModel().getColumn(2).setPreferredWidth(150);  // Datei
        table.getColumnModel().getColumn(3).setPreferredWidth(120);  // Objekt/Zeile
        table.getColumnModel().getColumn(4).setPreferredWidth(160);  // Modell/Element

        scrollPane = new JScrollPane(table);
        scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        add(scrollPane, "cell 0 2, grow");

        // Empty state panel
        emptyPanel = new JPanel(new MigLayout("fill", "[center]", "[center]"));
        emptyPanel.setBackground(UIManager.getColor("Panel.background"));
        JLabel emptyStateLabel = new JLabel(UiText.get("message.emptyState"));
        emptyStateLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
        emptyStateLabel.setFont(emptyStateLabel.getFont().deriveFont(Font.PLAIN, 14f));
        emptyPanel.add(emptyStateLabel, "cell 0 0");
        add(emptyPanel, "cell 0 2, grow");

        // Bottom action bar
        JPanel bottomBar = new JPanel(new MigLayout("insets 4 0 0 0, fillx", "[grow][]", "[]"));
        JButton exportButton = new JButton(UiText.get("button.exportCsv"));
        exportButton.addActionListener(e -> exportToCsv());
        bottomBar.add(exportButton, "cell 1 0");
        add(bottomBar, "cell 0 3, growx");

        showEmptyState(true);
    }

    private void showEmptyState(boolean empty) {
        emptyPanel.setVisible(empty);
        scrollPane.setVisible(!empty);
        infoLabel.setVisible(!empty);
        revalidate();
        repaint();
    }

    public void setMessages(List<ValidationMessage> messages) {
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

        showEmptyState(messages.isEmpty());
    }

    public void clear() {
        tableModel.setRowCount(0);
        infoLabel.setText(" ");
        infoLabel.setEnabled(false);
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

    private void exportToCsv() {
        StringBuilder csv = new StringBuilder();
        for (int i = 0; i < tableModel.getColumnCount(); i++) {
            if (i > 0) csv.append(";");
            csv.append(escapeCsv(tableModel.getColumnName(i)));
        }
        csv.append("\n");

        for (int row = 0; row < tableModel.getRowCount(); row++) {
            for (int col = 0; col < tableModel.getColumnCount(); col++) {
                if (col > 0) csv.append(";");
                Object val = tableModel.getValueAt(row, col);
                csv.append(escapeCsv(val != null ? val.toString() : ""));
            }
            csv.append("\n");
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("meldungen.csv"));
        int result = chooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try {
                java.nio.file.Files.writeString(chooser.getSelectedFile().toPath(), csv.toString());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Export fehlgeschlagen: " + ex.getMessage(),
                    "Fehler", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private String escapeCsv(String s) {
        if (s == null) return "";
        if (s.contains(";") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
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
