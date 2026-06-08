package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.validation.groovy.engine.RuleCompilationResult;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.List;

public class DiagnosticsPanel extends JPanel {

    public DiagnosticsPanel() {
        super(new MigLayout("insets 0, fill, wrap", "[grow]", "[][grow]"));
    }

    public void setDiagnostics(List<RuleCompilationResult.Diagnostic> diagnostics, List<Path> sourceFiles) {
        removeAll();

        if (diagnostics == null || diagnostics.isEmpty()) {
            JLabel noIssues = new JLabel(UiText.get("groovy.diagnostics.noIssues"));
            noIssues.setForeground(new Color(0x2E7D32));
            add(noIssues, "cell 0 0");
            revalidate();
            repaint();
            return;
        }

        // Header summary
        long errors = diagnostics.stream()
            .filter(d -> d.severity() == RuleCompilationResult.DiagnosticSeverity.ERROR).count();
        long warnings = diagnostics.stream()
            .filter(d -> d.severity() == RuleCompilationResult.DiagnosticSeverity.WARNING).count();
        JLabel summary = new JLabel(
            String.format(UiText.get("groovy.diagnostics.summary"), errors, warnings));
        summary.setFont(summary.getFont().deriveFont(Font.BOLD, 12f));
        Color summaryColor = errors > 0
            ? new Color(0xB71C1C) : new Color(0xF57F17);
        summary.setForeground(summaryColor);
        add(summary, "cell 0 0, growx, gapbottom 6");

        // Diagnostics list
        JPanel listPanel = new JPanel(new MigLayout("insets 0, fillx, wrap, gap 4", "[grow]", "[]"));
        for (RuleCompilationResult.Diagnostic d : diagnostics) {
            JPanel item = createDiagnosticItem(d);
            listPanel.add(item, "growx");
        }

        JScrollPane scroll = new JScrollPane(listPanel,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        add(scroll, "cell 0 1, grow");
        revalidate();
        repaint();
    }

    private JPanel createDiagnosticItem(RuleCompilationResult.Diagnostic d) {
        JPanel panel = new JPanel(new MigLayout("insets 6 8 6 8, fillx, wrap, gap 2", "[grow]", "[]"));

        boolean isError = d.severity() == RuleCompilationResult.DiagnosticSeverity.ERROR;
        String prefix = isError ? "\u2717" : "\u26a0";
        Color color = isError ? new Color(0xB71C1C) : new Color(0xF57F17);

        // File + line location
        StringBuilder locBuilder = new StringBuilder();
        d.file().ifPresent(file -> {
            locBuilder.append(file.getFileName() != null ? file.getFileName().toString() : file.toString());
            d.line().ifPresent(line -> locBuilder.append(':').append(line));
        });

        // Code + message
        StringBuilder msgBuilder = new StringBuilder();
        if (d.code() != null) {
            msgBuilder.append('[').append(d.code()).append("] ");
        }
        msgBuilder.append(d.message());
        d.ruleId().ifPresent(rid -> msgBuilder.append(" (Regel: ").append(rid.value()).append(")"));

        JLabel locLabel = new JLabel(prefix + " " + locBuilder.toString());
        locLabel.setForeground(Color.GRAY);
        locLabel.setFont(locLabel.getFont().deriveFont(11f));
        panel.add(locLabel, "cell 0 0");

        JLabel msgLabel = new JLabel(msgBuilder.toString());
        msgLabel.setForeground(color);
        panel.add(msgLabel, "cell 0 1");

        panel.setBackground(isError
            ? new Color(0xFFEBEE) : new Color(0xFFF8E1));
        panel.setBorder(BorderFactory.createLineBorder(
            isError ? new Color(0xEF9A9A) : new Color(0xFFE082)));

        return panel;
    }

    public static void show(Window owner, List<RuleCompilationResult.Diagnostic> diagnostics, List<Path> sourceFiles) {
        JDialog dialog;
        if (owner instanceof Frame f) {
            dialog = new JDialog(f, UiText.get("groovy.diagnostics.title"), true);
        } else {
            dialog = new JDialog(owner, UiText.get("groovy.diagnostics.title"), Dialog.ModalityType.APPLICATION_MODAL);
        }
        dialog.setLayout(new BorderLayout());
        dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        DiagnosticsPanel panel = new DiagnosticsPanel();
        panel.setDiagnostics(diagnostics, sourceFiles);
        JScrollPane scroll = new JScrollPane(panel,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        dialog.add(scroll, BorderLayout.CENTER);

        JButton closeButton = new JButton(UiText.get("button.ok"));
        closeButton.addActionListener(e -> dialog.dispose());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setBorder(BorderFactory.createEmptyBorder(0, 12, 12, 12));
        bottom.add(closeButton);
        dialog.add(bottom, BorderLayout.SOUTH);

        dialog.pack();
        dialog.setMinimumSize(new Dimension(500, 300));
        dialog.setSize(new Dimension(600, 400));
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    public void clear() {
        removeAll();
        revalidate();
        repaint();
    }
}
