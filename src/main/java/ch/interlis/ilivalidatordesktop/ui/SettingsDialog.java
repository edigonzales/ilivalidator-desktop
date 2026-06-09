package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.config.AppPreferences;
import ch.interlis.ilivalidatordesktop.validation.groovy.worker.WorkerProcessManager;
import ch.interlis.ilivalidatordesktop.util.UiText;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.List;

/**
 * Modal settings dialog.
 *
 * <p>Phase 5 categories:</p>
 * <ul>
 *   <li><b>Allgemein</b> – Language, Look &amp; Feel, Window state, Last profile</li>
 *   <li><b>Repositories</b> – Default model repositories</li>
 *   <li><b>Netzwerk</b> – Proxy host / port</li>
 *   <li><b>Erweitert</b> – Reset to defaults</li>
 * </ul>
 */
public class SettingsDialog extends JDialog {

    private boolean saved = false;
    private boolean lafChanged = false;

    // UI components
    private JComboBox<String> lafCombo;
    private JComboBox<String> languageCombo;
    private JCheckBox rememberWindowCheck;
    private JCheckBox loadLastProfileCheck;
    private final JTextField proxyHostField = new JTextField(20);
    private final JTextField proxyPortField = new JTextField(6);
    private final JTextArea reposArea = new JTextArea(4, 40);

    // Phase 10: Worker-Konfiguration
    private JCheckBox groovyInProcessCheck;
    private JSpinner workerHeapSpinner;
    private JComboBox<String> workerGcCombo;
    private JLabel heapLabel;
    private JLabel gcLabel;

    public SettingsDialog(Frame owner) {
        super(owner, UiText.get("dialog.settings.title"), true);
        initialize();
    }

    private void initialize() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(560, 460);
        setMinimumSize(new Dimension(480, 380));
        setLocationRelativeTo(getOwner());

        JPanel panel = new JPanel(new MigLayout("insets 16 16 16 16, fill, wrap",
            "[grow]", "[grow][]"));

        // Tabbed categories
        JTabbedPane tabs = new JTabbedPane();

        // --- General tab ---
        JPanel generalPanel = new JPanel(new MigLayout("fillx, wrap", "[][grow]", "[][][][]"));

        generalPanel.add(new JLabel(UiText.get("settings.language")), "cell 0 0");
        languageCombo = new JComboBox<>(new String[]{"Deutsch"}); // Only DE for now
        generalPanel.add(languageCombo, "cell 1 0");

        generalPanel.add(new JLabel(UiText.get("settings.laf")), "cell 0 1");
        lafCombo = new JComboBox<>(new String[]{
            UiText.get("laf.light"),
            UiText.get("laf.dark"),
            UiText.get("laf.system")
        });
        lafCombo.setSelectedIndex(AppPreferences.getLookAndFeelIndex());
        generalPanel.add(lafCombo, "cell 1 1");

        rememberWindowCheck = new JCheckBox(UiText.get("settings.rememberWindow"));
        rememberWindowCheck.setSelected(AppPreferences.isRememberWindow());
        generalPanel.add(rememberWindowCheck, "cell 0 2, span 2");

        loadLastProfileCheck = new JCheckBox(UiText.get("settings.loadLastProfile"));
        loadLastProfileCheck.setSelected(AppPreferences.isLoadLastProfile());
        generalPanel.add(loadLastProfileCheck, "cell 0 3, span 2");

        tabs.addTab(UiText.get("tab.general"), generalPanel);

        // --- Repositories tab ---
        JPanel reposPanel = new JPanel(new MigLayout("fill, wrap", "[grow]", "[][grow]"));
        reposPanel.add(new JLabel(UiText.get("settings.repositories")), "cell 0 0");
        reposArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        reposArea.setLineWrap(true);
        reposArea.setWrapStyleWord(true);
        reposPanel.add(new JScrollPane(reposArea), "cell 0 1, grow");
        tabs.addTab(UiText.get("tab.repositories"), reposPanel);

        // --- Network tab ---
        JPanel networkPanel = new JPanel(new MigLayout("fillx, wrap", "[][grow]", "[][]"));
        networkPanel.add(new JLabel(UiText.get("settings.proxyHost")), "cell 0 0");
        networkPanel.add(proxyHostField, "cell 1 0");
        networkPanel.add(new JLabel(UiText.get("settings.proxyPort")), "cell 0 1");
        networkPanel.add(proxyPortField, "cell 1 1");
        tabs.addTab(UiText.get("tab.network"), networkPanel);

        // --- Advanced tab ---
        JPanel advancedPanel = new JPanel(new MigLayout("fillx, wrap", "[grow]", "[][]"));
        advancedPanel.add(new JLabel(UiText.get("settings.resetHint")), "cell 0 0");
        JButton resetButton = new JButton(UiText.get("button.resetSettings"));
        resetButton.addActionListener(e -> resetToDefaults());
        advancedPanel.add(resetButton, "cell 0 1");
        tabs.addTab(UiText.get("tab.advanced"), advancedPanel);

        // --- Worker tab (Phase 10) ---
        JPanel workerPanel = new JPanel(new MigLayout("fillx, wrap", "[][grow]", "[][][]p[][][]"));
        int systemRamMb = WorkerProcessManager.getSystemRamMb();

        groovyInProcessCheck = new JCheckBox(UiText.get("settings.worker.inProcess"));
        groovyInProcessCheck.setToolTipText(UiText.get("settings.worker.inProcess.tooltip"));
        groovyInProcessCheck.setSelected(AppPreferences.isGroovyInProcess());
        workerPanel.add(groovyInProcessCheck, "cell 0 0, span 2, wrap");

        JLabel ramLabel = new JLabel(String.format(UiText.get("settings.worker.systemRam"), systemRamMb));
        workerPanel.add(ramLabel, "cell 0 1, span 2, wrap");

        int defaultHeap = resolveEffectiveHeap();
        int maxHeap = systemRamMb > 0 ? systemRamMb : 8192;

        heapLabel = new JLabel(UiText.get("settings.worker.heap"));
        workerPanel.add(heapLabel, "cell 0 2");
        SpinnerNumberModel heapModel = new SpinnerNumberModel(defaultHeap, 64, maxHeap, 64);
        workerHeapSpinner = new JSpinner(heapModel);
        workerHeapSpinner.setEditor(new JSpinner.NumberEditor(workerHeapSpinner, "#"));
        workerPanel.add(workerHeapSpinner, "cell 1 2");

        gcLabel = new JLabel(UiText.get("settings.worker.gc"));
        workerPanel.add(gcLabel, "cell 0 3");
        workerGcCombo = new JComboBox<>(WorkerProcessManager.availableGcLabels().toArray(new String[0]));
        workerGcCombo.setSelectedIndex(WorkerProcessManager.gcIndexFrom(resolveCurrentGc()));
        workerPanel.add(workerGcCombo, "cell 1 3");

        JLabel workerHint = new JLabel(UiText.get("settings.worker.hint"));
        workerHint.setEnabled(false);
        workerPanel.add(workerHint, "cell 0 4, span 2");

        updateWorkerFieldsEnabled();

        groovyInProcessCheck.addActionListener(e -> updateWorkerFieldsEnabled());

        tabs.addTab(UiText.get("tab.worker"), workerPanel);

        panel.add(tabs, "cell 0 0, grow");

        // Bottom buttons
        JPanel bottom = new JPanel(new MigLayout("insets 8 0 0 0, fillx", "[grow][][]", "[]"));
        JButton okButton = new JButton(UiText.get("button.ok"));
        okButton.addActionListener(e -> {
            int oldLaf = AppPreferences.getLookAndFeelIndex();
            saveSettings();
            saved = true;
            lafChanged = (oldLaf != lafCombo.getSelectedIndex());
            dispose();
        });
        JButton cancelButton = new JButton(UiText.get("button.cancel"));
        cancelButton.addActionListener(e -> dispose());

        bottom.add(new JPanel(), "cell 0 0");
        bottom.add(okButton, "cell 1 0");
        bottom.add(cancelButton, "cell 2 0");
        panel.add(bottom, "cell 0 1, growx");

        setContentPane(panel);

        // Load current values
        loadSettings();
    }

    private int resolveEffectiveHeap() {
        int saved = AppPreferences.getWorkerHeapMb();
        if (saved > 0) return saved;
        return WorkerProcessManager.computeDefaultHeapMb();
    }

    private WorkerProcessManager.Gc resolveCurrentGc() {
        String saved = AppPreferences.getWorkerGc();
        try {
            return WorkerProcessManager.Gc.valueOf(saved);
        } catch (IllegalArgumentException e) {
            return WorkerProcessManager.Gc.G1GC;
        }
    }

    private void updateWorkerFieldsEnabled() {
        boolean inProcess = groovyInProcessCheck.isSelected();
        workerHeapSpinner.setEnabled(!inProcess);
        workerGcCombo.setEnabled(!inProcess);
        heapLabel.setEnabled(!inProcess);
        gcLabel.setEnabled(!inProcess);
    }

    private void loadSettings() {
        // Repositories
        List<String> repos = AppPreferences.getRepositories();
        reposArea.setText(String.join("\n", repos));

        // Proxy
        proxyHostField.setText(AppPreferences.getProxyHost());
        proxyPortField.setText(AppPreferences.getProxyPort());
    }

    private void saveSettings() {
        // Repositories (one per line -> semicolon)
        String reposText = reposArea.getText();
        List<String> repos = Arrays.stream(reposText.split("\n"))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList();
        AppPreferences.saveRepositories(repos);

        // Proxy
        AppPreferences.saveProxy(proxyHostField.getText().trim(), proxyPortField.getText().trim());

        // Look & Feel
        AppPreferences.saveLookAndFeelIndex(lafCombo.getSelectedIndex());

        // General options
        AppPreferences.setRememberWindow(rememberWindowCheck.isSelected());
        AppPreferences.setLoadLastProfile(loadLastProfileCheck.isSelected());

        // Worker settings (Phase 10)
        AppPreferences.setGroovyInProcess(groovyInProcessCheck.isSelected());
        if (!groovyInProcessCheck.isSelected()) {
            AppPreferences.setWorkerHeapMb((Integer) workerHeapSpinner.getValue());
            AppPreferences.setWorkerGc(WorkerProcessManager.gcFromIndex(workerGcCombo.getSelectedIndex()).name());
        }
    }

    private void resetToDefaults() {
        AppPreferences.resetToDefaults();
        lafCombo.setSelectedIndex(0);
        rememberWindowCheck.setSelected(true);
        loadLastProfileCheck.setSelected(false);
        groovyInProcessCheck.setSelected(false);
        int defaultHeap = WorkerProcessManager.computeDefaultHeapMb();
        workerHeapSpinner.setValue(defaultHeap);
        workerGcCombo.setSelectedIndex(0);
        updateWorkerFieldsEnabled();
        loadSettings();
    }

    public boolean isSaved() {
        return saved;
    }

    /**
     * Returns true if the Look & Feel selection changed.
     * The caller may need to restart the application for the change to take full effect.
     */
    public boolean isLafChanged() {
        return lafChanged;
    }
}
