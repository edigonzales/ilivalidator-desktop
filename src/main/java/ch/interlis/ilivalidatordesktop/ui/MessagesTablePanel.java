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
 */
public class MessagesTablePanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JTable table;

    private static final String[] COLUMNS = {
        UiText.get("message.type"),
        UiText.get("message.message"),
        UiText.get("message.source"),
        UiText.get("message.objectLine"),
        UiText.get("message.modelElement")
    };

    public MessagesTablePanel() {
        super(new MigLayout("insets 4, fill, wrap", "[grow]", "[grow][]"));

        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setDefaultRenderer(Object.class, new SeverityCellRenderer());

        // Column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(400);
        table.getColumnModel().getColumn(2).setPreferredWidth(150);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);

        JScrollPane scroll = new JScrollPane(table);
        add(scroll, "cell 0 0, grow");

        // Export button
        JButton exportButton = new JButton(UiText.get("button.exportCsv"));
        exportButton.addActionListener(e -> exportToCsv());
        add(exportButton, "cell 0 1, align right");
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
    }

    public void clear() {
        tableModel.setRowCount(0);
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
        // Phase 2 basic: collect data and let user save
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

    /**
     * Custom renderer that colors rows based on severity in column 0.
     */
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
