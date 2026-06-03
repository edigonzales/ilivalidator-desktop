package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.core.IlivalidatorFacade;
import ch.interlis.ilivalidatordesktop.core.ValidationOptions;
import ch.interlis.ilivalidatordesktop.core.ValidationRunRequest;
import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.List;

/**
 * Main application window (Hauptfenster).
 *
 * <p>Wires together {@link TransferFilesPanel}, {@link ProfilePanel},
 * {@link AdvancedOptionsPanel}, {@link RunPanel}, and {@link ResultPanel}
 * and drives validation via {@link IlivalidatorFacade}.</p>
 */
public class MainFrame extends JFrame implements IlivalidatorFacade.RunListener {

    private static final int DEFAULT_WIDTH = 960;
    private static final int DEFAULT_HEIGHT = 800;

    private final TransferFilesPanel transferPanel;
    private final ProfilePanel profilePanel;
    private final AdvancedOptionsPanel advancedPanel;
    private final RunPanel runPanel;
    private final ResultPanel resultPanel;
    private final IlivalidatorFacade facade = new IlivalidatorFacade();

    private boolean optionsVisible = false;

    public MainFrame() {
        super(UiText.get("app.title"));
        initialize();

        transferPanel = new TransferFilesPanel();
        profilePanel = new ProfilePanel();
        advancedPanel = new AdvancedOptionsPanel();
        runPanel = new RunPanel();
        resultPanel = new ResultPanel();

        buildContent();
        wireActions();
    }

    private void initialize() {
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(DEFAULT_WIDTH, DEFAULT_HEIGHT);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(720, 500));
    }

    private void buildContent() {
        setLayout(new BorderLayout());

        // --- Header ---
        JPanel header = createHeaderPanel();
        add(header, BorderLayout.NORTH);

        // --- Main content area ---
        JPanel content = new JPanel(new MigLayout(
            "insets 8 12 8 12, fillx, wrap",
            "[grow]",
            "[][][][][grow]"
        ));

        content.add(transferPanel, "cell 0 0, growx");
        content.add(profilePanel, "cell 0 1, growx");
        content.add(advancedPanel, "cell 0 2, growx, hidemode 2");
        advancedPanel.setVisible(false);
        content.add(runPanel, "cell 0 3, growx");
        content.add(resultPanel, "cell 0 4, grow, span 1");

        add(new JScrollPane(content), BorderLayout.CENTER);

        // --- Status bar ---
        JLabel statusBar = new JLabel(UiText.get("status.ready"));
        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        add(statusBar, BorderLayout.SOUTH);
    }

    private JPanel createHeaderPanel() {
        JPanel panel = new JPanel(new MigLayout("insets 8 12 8 12, fillx", "[]push[][][]", "[]"));

        JLabel titleLabel = new JLabel("\u25b7 " + UiText.get("app.title"));
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 18f));
        panel.add(titleLabel, "cell 0 0");

        JButton reposButton = new JButton(UiText.get("button.repositories"));
        reposButton.setEnabled(false); // Phase 3
        panel.add(reposButton, "cell 1 0");

        JButton settingsButton = new JButton(UiText.get("button.settings"));
        settingsButton.setEnabled(false); // Phase 3
        panel.add(settingsButton, "cell 2 0");

        JButton aboutButton = new JButton(UiText.get("button.about"));
        aboutButton.addActionListener(e -> showAboutDialog());
        panel.add(aboutButton, "cell 3 0");

        return panel;
    }

    private void wireActions() {
        // Validate button
        runPanel.getValidateButton().addActionListener(e -> startValidation());

        // Show/Hide options
        runPanel.getShowOptionsButton().addActionListener(e -> toggleOptions());

        // Enable validate button only when files are present
        transferPanel.setOnFilesChanged(files -> {
            runPanel.getValidateButton().setEnabled(!files.isEmpty());
        });
        runPanel.getValidateButton().setEnabled(false);
    }

    private void toggleOptions() {
        optionsVisible = !optionsVisible;
        advancedPanel.setVisible(optionsVisible);
        runPanel.getShowOptionsButton().setText(
            optionsVisible ? UiText.get("button.hideOptions") : UiText.get("button.showOptions")
        );
        revalidate();
        repaint();
    }

    private void startValidation() {
        List<String> files = transferPanel.getFiles();
        if (files.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                UiText.get("error.noFiles"),
                UiText.get("error.title"),
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Build options from UI
        ValidationOptions options = new ValidationOptions();
        options.configFile = profilePanel.getConfigFile();
        options.metaConfigFile = profilePanel.getMetaConfigFile();

        String models = profilePanel.getModels();
        if (!models.isBlank()) {
            options.modelNames = Arrays.asList(models.split(";"));
        }

        // Advanced options
        options.textLogFile = advancedPanel.getTextLogFile();
        options.logTime = advancedPanel.isLogTime();
        options.xtfLogFile = advancedPanel.getXtfLogFile();
        options.csvLogFile = advancedPanel.getCsvLogFile();
        options.verbose = advancedPanel.isVerbose();
        options.trace = advancedPanel.isTrace();

        try {
            facade.runValidation(new ValidationRunRequest(files, options), this);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                UiText.get("error.title"), JOptionPane.INFORMATION_MESSAGE);
        }
    }

    @Override
    public void onStarted() {
        SwingUtilities.invokeLater(() -> {
            runPanel.getValidateButton().setEnabled(false);
            runPanel.getShowOptionsButton().setEnabled(false);
            resultPanel.setRunning();
        });
    }

    @Override
    public void onProgress(String status) {
        // Could update a progress label here
    }

    @Override
    public void onCompleted(ValidationRunResult result) {
        SwingUtilities.invokeLater(() -> {
            resultPanel.setResult(result);
            runPanel.getValidateButton().setEnabled(true);
            runPanel.getShowOptionsButton().setEnabled(true);
        });
    }

    @Override
    public void onError(Exception exception) {
        SwingUtilities.invokeLater(() -> {
            resultPanel.setError(exception.getMessage());
            runPanel.getValidateButton().setEnabled(true);
            runPanel.getShowOptionsButton().setEnabled(true);
        });
    }

    private void showAboutDialog() {
        AboutDialog dialog = new AboutDialog(this);
        dialog.setVisible(true);
    }
}
