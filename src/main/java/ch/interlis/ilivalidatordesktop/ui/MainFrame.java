package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.config.AppPreferences;
import ch.interlis.ilivalidatordesktop.config.ProfileRepository;
import ch.interlis.ilivalidatordesktop.config.ValidationProfile;
import ch.interlis.ilivalidatordesktop.core.IlivalidatorFacade;
import ch.interlis.ilivalidatordesktop.core.ValidationOptions;
import ch.interlis.ilivalidatordesktop.core.ValidationRunRequest;
import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.ui.tools.ToolsPanel;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;
import java.util.List;

/**
 * Main application window (Hauptfenster) with tabbed layout.
 *
 * <p>Tabs:</p>
 * <ul>
 *   <li><b>Validierung</b> – main validation workflow</li>
 *   <li><b>Werkzeuge</b> – repository / ilidata tools (Phase 5)</li>
 * </ul>
 */
public class MainFrame extends JFrame implements IlivalidatorFacade.RunListener {

    private static final int DEFAULT_WIDTH = 960;
    private static final int DEFAULT_HEIGHT = 850;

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

        buildTabs();
        wireActions();
    }

    private void initialize() {
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        int x = AppPreferences.getWindowX(50);
        int y = AppPreferences.getWindowY(50);
        int w = AppPreferences.getWindowWidth(DEFAULT_WIDTH);
        int h = AppPreferences.getWindowHeight(DEFAULT_HEIGHT);
        setBounds(x, y, w, h);

        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(720, 550));

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                AppPreferences.saveWindowBounds(getX(), getY(), getWidth(), getHeight());
            }
        });
    }

    private void buildTabs() {
        setLayout(new BorderLayout());

        // Header with title and buttons
        JPanel header = createHeaderPanel();
        add(header, BorderLayout.NORTH);

        // TabbedPane
        JTabbedPane tabs = new JTabbedPane();

        // --- Validation tab ---
        JPanel validationPanel = new JPanel(new MigLayout(
            "insets 8 12 8 12, fillx, wrap", "[grow]", "[][][][][grow]"
        ));
        validationPanel.add(transferPanel, "cell 0 0, growx");
        validationPanel.add(profilePanel, "cell 0 1, growx");
        validationPanel.add(advancedPanel, "cell 0 2, growx, hidemode 2");
        advancedPanel.setVisible(false);
        validationPanel.add(runPanel, "cell 0 3, growx");
        validationPanel.add(resultPanel, "cell 0 4, grow, span 1");

        JScrollPane validationScroll = new JScrollPane(validationPanel);
        tabs.addTab(UiText.get("tab.validation"), validationScroll);

        // --- Tools tab ---
        ToolsPanel toolsPanel = new ToolsPanel();
        tabs.addTab(UiText.get("tab.tools"), toolsPanel);

        add(tabs, BorderLayout.CENTER);

        // Status bar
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
        reposButton.setToolTipText(UiText.get("tooltip.repositories"));
        reposButton.addActionListener(e -> showRepositoryDialog());
        panel.add(reposButton, "cell 1 0");

        JButton settingsButton = new JButton(UiText.get("button.settings"));
        settingsButton.setToolTipText(UiText.get("tooltip.settings"));
        settingsButton.addActionListener(e -> showSettingsDialog());
        panel.add(settingsButton, "cell 2 0");

        JButton aboutButton = new JButton(UiText.get("button.about"));
        aboutButton.addActionListener(e -> showAboutDialog());
        panel.add(aboutButton, "cell 3 0");

        return panel;
    }

    private void wireActions() {
        runPanel.getValidateButton().addActionListener(e -> startValidation());
        runPanel.getShowOptionsButton().addActionListener(e -> toggleOptions());
        runPanel.getResetButton().addActionListener(e -> resetOptions());
        runPanel.getSaveProfileButton().addActionListener(e -> saveProfile());
        runPanel.getLoadProfileButton().addActionListener(e -> loadProfile());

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

    private void resetOptions() {
        advancedPanel.setReferenceData(new java.util.ArrayList<>());
        advancedPanel.setReferenceMappings(new java.util.ArrayList<>());
        advancedPanel.setValidationScope("");
        advancedPanel.setAllObjectsAccessible(false);

        advancedPanel.setForceTypeValidation(false);
        advancedPanel.setDisableAreaValidation(false);
        advancedPanel.setDisableConstraintValidation(false);
        advancedPanel.setMultiplicityOff(false);
        advancedPanel.setSinglePass(false);

        advancedPanel.setSkipPolygonBuilding(false);
        advancedPanel.setAllowItfAreaHoles(false);
        advancedPanel.setSimpleBoundary(false);

        advancedPanel.setMandatoryBaskets(new java.util.ArrayList<>());
        advancedPanel.setOptionalBaskets(new java.util.ArrayList<>());
        advancedPanel.setBannedBaskets(new java.util.ArrayList<>());

        advancedPanel.setRuntimeParameters(null);
        advancedPanel.setPluginFolder("");

        advancedPanel.setTextLogFile("");
        advancedPanel.setLogTime(false);
        advancedPanel.setXtfLogFile("");
        advancedPanel.setCsvLogFile("");
        advancedPanel.setVerbose(false);
        advancedPanel.setTrace(false);

        profilePanel.setConfigFile("");
        profilePanel.setMetaConfigFile("");
        profilePanel.setModels("");
    }

    // --- Profile Save / Load ---

    private void saveProfile() {
        String name = JOptionPane.showInputDialog(this,
            UiText.get("profile.savePrompt"),
            "Mein Profil");
        if (name == null || name.isBlank()) return;

        ValidationProfile profile = new ValidationProfile();
        profile.setName(name.trim());
        profile.setConfigFile(profilePanel.getConfigFile());
        profile.setMetaConfigFile(profilePanel.getMetaConfigFile());

        String models = profilePanel.getModels();
        profile.setModelNames(models.isBlank() ? null : Arrays.asList(models.split(";")));

        profile.setReferenceData(advancedPanel.getReferenceData());
        profile.setReferenceMappings(advancedPanel.getReferenceMappings());
        profile.setValidationScope(advancedPanel.getValidationScope());
        profile.setAllObjectsAccessible(advancedPanel.isAllObjectsAccessible());

        profile.setForceTypeValidation(advancedPanel.isForceTypeValidation());
        profile.setDisableAreaValidation(advancedPanel.isDisableAreaValidation());
        profile.setDisableConstraintValidation(advancedPanel.isDisableConstraintValidation());
        profile.setMultiplicityOff(advancedPanel.isMultiplicityOff());
        profile.setSinglePass(advancedPanel.isSinglePass());

        profile.setSkipPolygonBuilding(advancedPanel.isSkipPolygonBuilding());
        profile.setAllowItfAreaHoles(advancedPanel.isAllowItfAreaHoles());
        profile.setSimpleBoundary(advancedPanel.isSimpleBoundary());

        profile.setMandatoryBaskets(advancedPanel.getMandatoryBaskets());
        profile.setOptionalBaskets(advancedPanel.getOptionalBaskets());
        profile.setBannedBaskets(advancedPanel.getBannedBaskets());

        profile.setRuntimeParameters(advancedPanel.getRuntimeParameters());
        profile.setPluginFolder(advancedPanel.getPluginFolder());

        profile.setTextLogFile(advancedPanel.getTextLogFile());
        profile.setLogTime(advancedPanel.isLogTime());
        profile.setXtfLogFile(advancedPanel.getXtfLogFile());
        profile.setCsvLogFile(advancedPanel.getCsvLogFile());
        profile.setVerbose(advancedPanel.isVerbose());
        profile.setTrace(advancedPanel.isTrace());

        profile.setModelDirectories(AppPreferences.getRepositories());
        profile.setProxyHost(AppPreferences.getProxyHost());
        profile.setProxyPort(AppPreferences.getProxyPort());

        try {
            ProfileRepository.save(profile);
            JOptionPane.showMessageDialog(this,
                UiText.get("profile.saved") + ": " + name,
                UiText.get("dialog.about.title"),
                JOptionPane.INFORMATION_MESSAGE);
            profilePanel.refreshProfileList();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                "Fehler beim Speichern: " + ex.getMessage(),
                UiText.get("error.title"),
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadProfile() {
        List<String> profiles = ProfileRepository.list();
        if (profiles.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                "Keine gespeicherten Profile vorhanden.",
                UiText.get("error.title"),
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String selected = (String) JOptionPane.showInputDialog(this,
            "Profil ausw\u00e4hlen:",
            UiText.get("button.load"),
            JOptionPane.QUESTION_MESSAGE,
            null,
            profiles.toArray(),
            profiles.get(0));

        if (selected == null) return;

        ValidationProfile profile = ProfileRepository.load(selected);
        if (profile == null) {
            JOptionPane.showMessageDialog(this,
                "Profil nicht gefunden.",
                UiText.get("error.title"),
                JOptionPane.ERROR_MESSAGE);
            return;
        }

        profilePanel.applyProfile(profile, advancedPanel);

        if (!optionsVisible) {
            toggleOptions();
        }

        JOptionPane.showMessageDialog(this,
            UiText.get("profile.loaded") + ": " + selected,
            UiText.get("dialog.about.title"),
            JOptionPane.INFORMATION_MESSAGE);
    }

    // --- Dialogs ---

    private void showRepositoryDialog() {
        RepositoryDialog dialog = new RepositoryDialog(this);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            AppPreferences.saveRepositories(dialog.getRepositories());
        }
    }

    private void showSettingsDialog() {
        SettingsDialog dialog = new SettingsDialog(this);
        dialog.setVisible(true);
    }

    private void showAboutDialog() {
        AboutDialog dialog = new AboutDialog(this);
        dialog.setVisible(true);
    }

    // --- Validation ---

    private void startValidation() {
        List<String> files = transferPanel.getFiles();
        if (files.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                UiText.get("error.noFiles"),
                UiText.get("error.title"),
                JOptionPane.WARNING_MESSAGE);
            return;
        }

        ValidationOptions options = new ValidationOptions();
        options.configFile = profilePanel.getConfigFile();
        options.metaConfigFile = profilePanel.getMetaConfigFile();
        String models = profilePanel.getModels();
        if (!models.isBlank()) {
            options.modelNames = Arrays.asList(models.split(";"));
        }

        options.referenceData = advancedPanel.getReferenceData();
        options.referenceMappings = advancedPanel.getReferenceMappings();
        options.validationScope = advancedPanel.getValidationScope();
        options.allObjectsAccessible = advancedPanel.isAllObjectsAccessible();

        options.forceTypeValidation = advancedPanel.isForceTypeValidation();
        options.disableAreaValidation = advancedPanel.isDisableAreaValidation();
        options.disableConstraintValidation = advancedPanel.isDisableConstraintValidation();
        options.multiplicityOff = advancedPanel.isMultiplicityOff();
        options.singlePass = advancedPanel.isSinglePass();

        options.skipPolygonBuilding = advancedPanel.isSkipPolygonBuilding();
        options.allowItfAreaHoles = advancedPanel.isAllowItfAreaHoles();
        options.simpleBoundary = advancedPanel.isSimpleBoundary();

        options.mandatoryBaskets = advancedPanel.getMandatoryBaskets();
        options.optionalBaskets = advancedPanel.getOptionalBaskets();
        options.bannedBaskets = advancedPanel.getBannedBaskets();

        options.runtimeParameters = advancedPanel.getRuntimeParameters();
        options.pluginFolder = advancedPanel.getPluginFolder();

        options.textLogFile = advancedPanel.getTextLogFile();
        options.logTime = advancedPanel.isLogTime();
        options.xtfLogFile = advancedPanel.getXtfLogFile();
        options.csvLogFile = advancedPanel.getCsvLogFile();
        options.verbose = advancedPanel.isVerbose();
        options.trace = advancedPanel.isTrace();

        options.modelDirectories = AppPreferences.getRepositories();
        options.proxyHost = AppPreferences.getProxyHost();
        options.proxyPort = AppPreferences.getProxyPort();
        if (options.pluginFolder.isBlank()) {
            options.pluginFolder = AppPreferences.getPluginFolder();
        }

        try {
            facade.runValidation(new ValidationRunRequest(files, options), this);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                UiText.get("error.title"), JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // --- IlivalidatorFacade.RunListener ---

    @Override
    public void onStarted() {
        SwingUtilities.invokeLater(() -> {
            runPanel.getValidateButton().setEnabled(false);
            runPanel.getShowOptionsButton().setEnabled(false);
            runPanel.getSaveProfileButton().setEnabled(false);
            runPanel.getLoadProfileButton().setEnabled(false);
            resultPanel.setRunning();
        });
    }

    @Override
    public void onProgress(String status) {}

    @Override
    public void onCompleted(ValidationRunResult result) {
        SwingUtilities.invokeLater(() -> {
            resultPanel.setResult(result);
            runPanel.getValidateButton().setEnabled(true);
            runPanel.getShowOptionsButton().setEnabled(true);
            runPanel.getSaveProfileButton().setEnabled(true);
            runPanel.getLoadProfileButton().setEnabled(true);
        });
    }

    @Override
    public void onError(Exception exception) {
        SwingUtilities.invokeLater(() -> {
            resultPanel.setError(exception.getMessage());
            runPanel.getValidateButton().setEnabled(true);
            runPanel.getShowOptionsButton().setEnabled(true);
            runPanel.getSaveProfileButton().setEnabled(true);
            runPanel.getLoadProfileButton().setEnabled(true);
        });
    }
}
