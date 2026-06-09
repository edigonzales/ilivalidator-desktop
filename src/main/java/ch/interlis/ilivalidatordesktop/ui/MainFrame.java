package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.config.AppPreferences;
import ch.interlis.ilivalidatordesktop.config.ProfileRepository;
import ch.interlis.ilivalidatordesktop.config.RuleFileEntry;
import ch.interlis.ilivalidatordesktop.config.ValidationProfile;
import ch.interlis.ilivalidatordesktop.core.IlivalidatorFacade;
import ch.interlis.ilivalidatordesktop.core.RuleSetReference;
import ch.interlis.ilivalidatordesktop.core.ValidationOptions;
import ch.interlis.ilivalidatordesktop.core.ValidationRunRequest;
import ch.interlis.ilivalidatordesktop.core.ValidationRunResult;
import ch.interlis.ilivalidatordesktop.validation.groovy.engine.TrustManager;
import ch.interlis.ilivalidatordesktop.ui.workshop.RuleWorkshopFrame;
import ch.interlis.ilivalidatordesktop.util.UiText;
import com.formdev.flatlaf.FlatClientProperties;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * Main application window (Hauptfenster).
 *
 * <p>Wires together all panels and drives validation via {@link IlivalidatorFacade}.</p>
 *
 * <p>Layout per spec Phase 1:</p>
 * <pre>
 * JFrame (BorderLayout)
 * ├── NORTH  HeaderPanel
 * ├── CENTER JSplitPane (VERTICAL)
 * │   ├── TOP    InputScroll (vertical only) → InputPanel with cards
 * │   └── BOTTOM ResultPanel
 * └── SOUTH  StatusBar
 * </pre>
 */
public class MainFrame extends JFrame implements IlivalidatorFacade.RunListener {

    private static final int DEFAULT_WIDTH = 1180;
    private static final int DEFAULT_HEIGHT = 780;
    private static final int MIN_WIDTH = 980;
    private static final int MIN_HEIGHT = 680;

    private final TransferFilesPanel transferPanel;
    private final ProfilePanel profilePanel;
    private final GroovyRulesPanel groovyRulesPanel;
    private final ValidationPanel validationPanel;
    private final ResultPanel resultPanel;
    private final IlivalidatorFacade facade = new IlivalidatorFacade();
    private JSplitPane mainSplitPane;

    // Phase 3: advanced validation options, managed by modal dialog
    private ValidationOptions currentAdvancedOptions = new ValidationOptions();

    private JLabel statusBar;

    public MainFrame() {
        super(UiText.get("app.title"));
        initialize();

        transferPanel = new TransferFilesPanel();
        profilePanel = new ProfilePanel();
        groovyRulesPanel = new GroovyRulesPanel();
        validationPanel = new ValidationPanel();
        resultPanel = new ResultPanel();

        buildContent();
        wireActions();

        // Phase 5: auto-load last profile if configured
        maybeLoadLastProfile();

        // Phase 6: restore rule files
        List<RuleFileEntry> ruleFiles = AppPreferences.getRuleFiles();
        if (!ruleFiles.isEmpty()) {
            groovyRulesPanel.setEntries(ruleFiles);
        }
    }

    private void initialize() {
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        int x = AppPreferences.getWindowX(50);
        int y = AppPreferences.getWindowY(50);
        int w = AppPreferences.getWindowWidth(DEFAULT_WIDTH);
        int h = AppPreferences.getWindowHeight(DEFAULT_HEIGHT);
        setBounds(x, y, w, h);

        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(MIN_WIDTH, MIN_HEIGHT));
        setPreferredSize(new Dimension(DEFAULT_WIDTH, DEFAULT_HEIGHT));

        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                AppPreferences.saveWindowBounds(getX(), getY(), getWidth(), getHeight());
            }
        });
    }

    private void buildContent() {
        setLayout(new BorderLayout());

        // --- Menu bar ---
        setJMenuBar(createMenuBar());

        // --- Input panel (upper part of split) ---
        JPanel inputPanel = new JPanel(new MigLayout(
            "insets 10 14 10 14, fillx, wrap, gap 10",
            "[grow]",
            "[][][][]"
        ));
        inputPanel.add(transferPanel, "cell 0 0, growx");
        inputPanel.add(profilePanel, "cell 0 1, growx");
        inputPanel.add(groovyRulesPanel, "cell 0 2, growx");
        inputPanel.add(validationPanel, "cell 0 3, growx");

        JScrollPane inputScroll = new JScrollPane(inputPanel,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        inputScroll.setBorder(null);

        // --- Main split pane ---
        mainSplitPane = new JSplitPane(
            JSplitPane.VERTICAL_SPLIT,
            inputScroll,
            resultPanel
        );
        mainSplitPane.setResizeWeight(1.0);
        mainSplitPane.setContinuousLayout(true);
        mainSplitPane.setBorder(null);
        mainSplitPane.setDividerSize(7);
        mainSplitPane.putClientProperty(FlatClientProperties.STYLE,
            "gripDotSize: 3; gripGap: 2; gripColor: #888888; hoverColor: #e0e0e0; pressedColor: #cccccc;");

        add(mainSplitPane, BorderLayout.CENTER);

        // Position divider based on preferred sizes after the frame is laid out
        SwingUtilities.invokeLater(() -> {
            if (mainSplitPane != null) {
                mainSplitPane.resetToPreferredSizes();
            }
        });

        // --- Status bar ---
        statusBar = new JLabel(UiText.get("status.ready"));
        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
        add(statusBar, BorderLayout.SOUTH);
    }

    private JMenuBar createMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu(UiText.get("menu.file"));
        JMenuItem quitItem = new JMenuItem(UiText.get("menu.quit"));
        quitItem.addActionListener(e -> dispatchEvent(new java.awt.event.WindowEvent(this, java.awt.event.WindowEvent.WINDOW_CLOSING)));
        fileMenu.add(quitItem);
        menuBar.add(fileMenu);

        JMenu profileMenu = new JMenu(UiText.get("menu.profile"));
        JMenuItem loadItem = new JMenuItem(UiText.get("menu.loadProfile"));
        loadItem.addActionListener(e -> loadProfile());
        profileMenu.add(loadItem);
        JMenuItem saveItem = new JMenuItem(UiText.get("menu.saveProfile"));
        saveItem.addActionListener(e -> saveProfile());
        profileMenu.add(saveItem);
        profileMenu.addSeparator();
        JMenuItem resetItem = new JMenuItem(UiText.get("menu.resetProfile"));
        resetItem.addActionListener(e -> resetProfile());
        profileMenu.add(resetItem);
        menuBar.add(profileMenu);

        JMenu extrasMenu = new JMenu(UiText.get("menu.extras"));
        JMenuItem reposItem = new JMenuItem(UiText.get("menu.repositories"));
        reposItem.addActionListener(e -> showRepositoryDialog());
        extrasMenu.add(reposItem);
        extrasMenu.addSeparator();
        JMenuItem settingsItem = new JMenuItem(UiText.get("menu.settings"));
        settingsItem.addActionListener(e -> showSettingsDialog());
        extrasMenu.add(settingsItem);
        extrasMenu.addSeparator();
        JMenuItem workshopItem = new JMenuItem(UiText.get("workshop.menu"));
        workshopItem.addActionListener(e -> openRuleWorkshop());
        extrasMenu.add(workshopItem);
        menuBar.add(extrasMenu);

        JMenu helpMenu = new JMenu(UiText.get("menu.help"));
        JMenuItem aboutItem = new JMenuItem(UiText.get("menu.about"));
        aboutItem.addActionListener(e -> showAboutDialog());
        helpMenu.add(aboutItem);
        menuBar.add(helpMenu);

        return menuBar;
    }

    private void wireActions() {
        validationPanel.getValidateButton().addActionListener(e -> {
            if (validationPanel.isRunning()) {
                cancelValidation();
            } else {
                startValidation();
            }
        });
        validationPanel.getOptionsButton().addActionListener(e -> showOptionsDialog());

        transferPanel.setOnFilesChanged(files -> {
            boolean hasFiles = !files.isEmpty();
            validationPanel.setFilesAvailable(hasFiles);
        });
        validationPanel.setFilesAvailable(false);
    }

    private void showOptionsDialog() {
        ValidationOptionsDialog dialog = new ValidationOptionsDialog(this);
        dialog.setOptions(currentAdvancedOptions);
        dialog.setVisible(true);
        if (dialog.wasSaved()) {
            currentAdvancedOptions = dialog.getOptions();
            validationPanel.setOptionsSummary(formatOptionsSummary(currentAdvancedOptions));
        }
    }

    private String formatOptionsSummary(ValidationOptions o) {
        int count = 0;
        java.util.List<String> active = new java.util.ArrayList<>();
        if (o.forceTypeValidation) active.add("forceTypeValidation");
        if (o.disableConstraintValidation) active.add("disableConstraintValidation");
        if (o.disableAreaValidation) active.add("disableAreaValidation");
        if (o.multiplicityOff) active.add("multiplicityOff");
        if (o.singlePass) active.add("singlePass");
        if (o.allObjectsAccessible) active.add("allObjectsAccessible");
        if (o.skipPolygonBuilding) active.add("skipPolygonBuilding");
        if (o.allowItfAreaHoles) active.add("allowItfAreaHoles");
        if (o.simpleBoundary) active.add("simpleBoundary");
        if (o.logTime) active.add("logTime");
        if (o.verbose) active.add("verbose");
        if (o.trace) active.add("trace");
        if (!o.referenceData.isEmpty()) active.add("refdata");
        if (!o.referenceMappings.isEmpty()) active.add("refmapping");
        if (!o.mandatoryBaskets.isEmpty()) active.add("mandatoryBaskets");
        if (!o.optionalBaskets.isEmpty()) active.add("optionalBaskets");
        if (!o.bannedBaskets.isEmpty()) active.add("bannedBaskets");
        if (o.textLogFile != null && !o.textLogFile.isBlank()) active.add("textLog");
        if (o.xtfLogFile != null && !o.xtfLogFile.isBlank()) active.add("xtfLog");
        if (o.csvLogFile != null && !o.csvLogFile.isBlank()) active.add("csvLog");
        if (o.runtimeParameters != null && !o.runtimeParameters.isEmpty()) active.add("runtimeParams");
        if (o.pluginFolder != null && !o.pluginFolder.isBlank()) active.add("pluginFolder");

        if (active.isEmpty()) {
            return UiText.get("validation.optionsSummaryDefault");
        }
        if (active.size() <= 3) {
            return "Optionen: " + String.join(", ", active);
        }
        return "Optionen: " + active.size() + " Abweichungen";
    }

    private void resetOptions() {
        currentAdvancedOptions = new ValidationOptions();
        validationPanel.setOptionsSummary(UiText.get("validation.optionsSummaryDefault"));
        profilePanel.setConfigFile("");
        profilePanel.setMetaConfigFile("");
        profilePanel.setModels("");
    }

    // --- Profile State Management ---

    private void applyProfileToApp(ValidationProfile profile) {
        // Update visible fields
        profilePanel.applyProfile(profile);

        // Restore advanced options into the dialog state
        currentAdvancedOptions = new ValidationOptions();
        currentAdvancedOptions.forceTypeValidation = profile.isForceTypeValidation();
        currentAdvancedOptions.disableConstraintValidation = profile.isDisableConstraintValidation();
        currentAdvancedOptions.disableAreaValidation = profile.isDisableAreaValidation();
        currentAdvancedOptions.multiplicityOff = profile.isMultiplicityOff();
        currentAdvancedOptions.singlePass = profile.isSinglePass();
        currentAdvancedOptions.allObjectsAccessible = profile.isAllObjectsAccessible();
        currentAdvancedOptions.referenceData = profile.getReferenceData() != null
            ? new java.util.ArrayList<>(profile.getReferenceData()) : new java.util.ArrayList<>();
        currentAdvancedOptions.referenceMappings = profile.getReferenceMappings() != null
            ? new java.util.ArrayList<>(profile.getReferenceMappings()) : new java.util.ArrayList<>();
        currentAdvancedOptions.validationScope = profile.getValidationScope() != null
            ? profile.getValidationScope() : "";
        currentAdvancedOptions.mandatoryBaskets = profile.getMandatoryBaskets() != null
            ? new java.util.ArrayList<>(profile.getMandatoryBaskets()) : new java.util.ArrayList<>();
        currentAdvancedOptions.optionalBaskets = profile.getOptionalBaskets() != null
            ? new java.util.ArrayList<>(profile.getOptionalBaskets()) : new java.util.ArrayList<>();
        currentAdvancedOptions.bannedBaskets = profile.getBannedBaskets() != null
            ? new java.util.ArrayList<>(profile.getBannedBaskets()) : new java.util.ArrayList<>();
        currentAdvancedOptions.skipPolygonBuilding = profile.isSkipPolygonBuilding();
        currentAdvancedOptions.allowItfAreaHoles = profile.isAllowItfAreaHoles();
        currentAdvancedOptions.simpleBoundary = profile.isSimpleBoundary();
        currentAdvancedOptions.textLogFile = profile.getTextLogFile() != null
            ? profile.getTextLogFile() : "";
        currentAdvancedOptions.logTime = profile.isLogTime();
        currentAdvancedOptions.xtfLogFile = profile.getXtfLogFile() != null
            ? profile.getXtfLogFile() : "";
        currentAdvancedOptions.csvLogFile = profile.getCsvLogFile() != null
            ? profile.getCsvLogFile() : "";
        currentAdvancedOptions.verbose = profile.isVerbose();
        currentAdvancedOptions.trace = profile.isTrace();
        currentAdvancedOptions.runtimeParameters = profile.getRuntimeParameters() != null
            ? new java.util.HashMap<>(profile.getRuntimeParameters()) : new java.util.HashMap<>();
        currentAdvancedOptions.pluginFolder = profile.getPluginFolder() != null
            ? profile.getPluginFolder() : "";

        validationPanel.setOptionsSummary(formatOptionsSummary(currentAdvancedOptions));

        groovyRulesPanel.setEntries(profile.getGroovyRuleFiles());
    }

    private void resetProfile() {
        profilePanel.setConfigFile("");
        profilePanel.setMetaConfigFile("");
        profilePanel.setModels("");

        currentAdvancedOptions = new ValidationOptions();
        validationPanel.setOptionsSummary(UiText.get("validation.optionsSummaryDefault"));
        groovyRulesPanel.clear();
    }

    // --- Profile Save / Load (actions wired from ⋮ menu in ValidationPanel) ---

    private void saveProfile() {
        String name = JOptionPane.showInputDialog(this,
            UiText.get("profile.savePrompt"),
            UiText.get("profile.defaultName"));
        if (name == null || name.isBlank()) return;

        ValidationProfile profile = buildProfileFromCurrentState(name.trim());

        try {
            ProfileRepository.save(profile);
            AppPreferences.setLastProfile(name.trim());
            JOptionPane.showMessageDialog(this,
                UiText.get("profile.saved") + ": " + name,
                UiText.get("dialog.about.title"),
                JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                UiText.get("error.saveProfile") + ": " + ex.getMessage(),
                UiText.get("error.title"),
                JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadProfile() {
        List<String> profiles = ProfileRepository.list();
        if (profiles.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                UiText.get("profile.noneAvailable"),
                UiText.get("error.title"),
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String selected = (String) JOptionPane.showInputDialog(this,
            UiText.get("profile.loadPrompt"),
            UiText.get("button.load"),
            JOptionPane.QUESTION_MESSAGE,
            null,
            profiles.toArray(),
            profiles.get(0));

        if (selected == null) return;

        ValidationProfile profile = ProfileRepository.load(selected);
        if (profile == null) {
            JOptionPane.showMessageDialog(this,
                UiText.get("profile.notFound"),
                UiText.get("error.title"),
                JOptionPane.ERROR_MESSAGE);
            return;
        }
        applyProfileToApp(profile);
        AppPreferences.setLastProfile(selected);

        JOptionPane.showMessageDialog(this,
            UiText.get("profile.loaded") + ": " + selected,
            UiText.get("dialog.about.title"),
            JOptionPane.INFORMATION_MESSAGE);
    }

    private ValidationProfile buildProfileFromCurrentState(String name) {
        ValidationProfile profile = new ValidationProfile();
        profile.setName(name);
        profile.setConfigFile(profilePanel.getConfigFile());
        profile.setMetaConfigFile(profilePanel.getMetaConfigFile());

        String models = profilePanel.getModels();
        profile.setModelNames(models.isBlank() ? null : Arrays.asList(models.split(";")));

        profile.setForceTypeValidation(currentAdvancedOptions.forceTypeValidation);
        profile.setDisableConstraintValidation(currentAdvancedOptions.disableConstraintValidation);
        profile.setDisableAreaValidation(currentAdvancedOptions.disableAreaValidation);
        profile.setMultiplicityOff(currentAdvancedOptions.multiplicityOff);
        profile.setSinglePass(currentAdvancedOptions.singlePass);
        profile.setAllObjectsAccessible(currentAdvancedOptions.allObjectsAccessible);
        profile.setReferenceData(currentAdvancedOptions.referenceData);
        profile.setReferenceMappings(currentAdvancedOptions.referenceMappings);
        profile.setValidationScope(currentAdvancedOptions.validationScope);
        profile.setMandatoryBaskets(currentAdvancedOptions.mandatoryBaskets);
        profile.setOptionalBaskets(currentAdvancedOptions.optionalBaskets);
        profile.setBannedBaskets(currentAdvancedOptions.bannedBaskets);
        profile.setSkipPolygonBuilding(currentAdvancedOptions.skipPolygonBuilding);
        profile.setAllowItfAreaHoles(currentAdvancedOptions.allowItfAreaHoles);
        profile.setSimpleBoundary(currentAdvancedOptions.simpleBoundary);
        profile.setTextLogFile(currentAdvancedOptions.textLogFile);
        profile.setLogTime(currentAdvancedOptions.logTime);
        profile.setXtfLogFile(currentAdvancedOptions.xtfLogFile);
        profile.setCsvLogFile(currentAdvancedOptions.csvLogFile);
        profile.setVerbose(currentAdvancedOptions.verbose);
        profile.setTrace(currentAdvancedOptions.trace);
        profile.setRuntimeParameters(currentAdvancedOptions.runtimeParameters);
        profile.setPluginFolder(currentAdvancedOptions.pluginFolder);

        profile.setModelDirectories(AppPreferences.getRepositories());
        profile.setProxyHost(AppPreferences.getProxyHost());
        profile.setProxyPort(AppPreferences.getProxyPort());

        profile.setGroovyRuleFiles(groovyRulesPanel.getEntries());

        return profile;
    }

    private void maybeLoadLastProfile() {
        if (!AppPreferences.isLoadLastProfile()) return;
        String lastProfile = AppPreferences.getLastProfile();
        if (lastProfile.isBlank()) return;
        ValidationProfile profile = ProfileRepository.load(lastProfile);
        if (profile != null) {
            applyProfileToApp(profile);
        }
    }

    // --- Dialogs ---

    private void showRepositoryDialog() {
        RepositoryDialog dialog = new RepositoryDialog(this);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            AppPreferences.saveRepositories(dialog.getRepositories());
            AppPreferences.saveProxy(dialog.getProxyHost(), dialog.getProxyPort());
        }
    }

    private void showSettingsDialog() {
        SettingsDialog dialog = new SettingsDialog(this);
        dialog.setVisible(true);
        if (dialog.isSaved() && dialog.isLafChanged()) {
            JOptionPane.showMessageDialog(this,
                UiText.get("settings.lafRestartHint"),
                UiText.get("dialog.settings.title"),
                JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void showAboutDialog() {
        AboutDialog dialog = new AboutDialog(this);
        dialog.setVisible(true);
    }

    private void openRuleWorkshop() {
        RuleWorkshopFrame workshop = new RuleWorkshopFrame();
        workshop.setVisible(true);
    }

    private void cancelValidation() {
        facade.cancel();
        SwingUtilities.invokeLater(() -> {
            validationPanel.setRunning(false);
            statusBar.setText(UiText.get("status.cancelled"));
        });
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

        // Start from the advanced options managed by the dialog
        ValidationOptions options = new ValidationOptions();
        options.forceTypeValidation = currentAdvancedOptions.forceTypeValidation;
        options.disableConstraintValidation = currentAdvancedOptions.disableConstraintValidation;
        options.disableAreaValidation = currentAdvancedOptions.disableAreaValidation;
        options.multiplicityOff = currentAdvancedOptions.multiplicityOff;
        options.singlePass = currentAdvancedOptions.singlePass;
        options.allObjectsAccessible = currentAdvancedOptions.allObjectsAccessible;
        options.referenceData = currentAdvancedOptions.referenceData;
        options.referenceMappings = currentAdvancedOptions.referenceMappings;
        options.validationScope = currentAdvancedOptions.validationScope;
        options.mandatoryBaskets = currentAdvancedOptions.mandatoryBaskets;
        options.optionalBaskets = currentAdvancedOptions.optionalBaskets;
        options.bannedBaskets = currentAdvancedOptions.bannedBaskets;
        options.skipPolygonBuilding = currentAdvancedOptions.skipPolygonBuilding;
        options.allowItfAreaHoles = currentAdvancedOptions.allowItfAreaHoles;
        options.simpleBoundary = currentAdvancedOptions.simpleBoundary;
        options.textLogFile = currentAdvancedOptions.textLogFile;
        if (options.textLogFile == null || options.textLogFile.isBlank()) {
            try {
                Path tempLog = Files.createTempFile("ilivalidator-", ".log");
                tempLog.toFile().deleteOnExit();
                options.textLogFile = tempLog.toString();
            } catch (IOException e) {
                // Continue without default logfile
            }
        }
        resultPanel.setLogFilePath(options.textLogFile);
        options.logTime = currentAdvancedOptions.logTime;
        options.xtfLogFile = currentAdvancedOptions.xtfLogFile;
        options.csvLogFile = currentAdvancedOptions.csvLogFile;
        options.verbose = currentAdvancedOptions.verbose;
        options.trace = currentAdvancedOptions.trace;
        options.runtimeParameters = currentAdvancedOptions.runtimeParameters;
        options.pluginFolder = currentAdvancedOptions.pluginFolder;

        // Overlay main-window fields
        options.configFile = profilePanel.getConfigFile();
        options.metaConfigFile = profilePanel.getMetaConfigFile();
        String models = profilePanel.getModels();
        if (!models.isBlank()) {
            options.modelNames = Arrays.asList(models.split(";"));
        }

        // Global settings
        options.modelDirectories = AppPreferences.getRepositories();
        options.proxyHost = AppPreferences.getProxyHost();
        options.proxyPort = AppPreferences.getProxyPort();
        if (options.pluginFolder == null || options.pluginFolder.isBlank()) {
            options.pluginFolder = AppPreferences.getPluginFolder();
        }

        // Build rule set references from entries
        List<RuleSetReference> ruleSetRefs = buildRuleSetReferences();

        try {
            facade.runValidation(new ValidationRunRequest(files, options, ruleSetRefs), this);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(),
                UiText.get("error.title"), JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private List<RuleSetReference> buildRuleSetReferences() {
        List<RuleFileEntry> entries = groovyRulesPanel.getEntries();
        List<RuleSetReference> refs = new java.util.ArrayList<>();
        for (RuleFileEntry entry : entries) {
            Path path = entry.toPath();
            if (path == null || !Files.isRegularFile(path)) continue;

            if (entry.isEnabled() && TrustManager.isUntrustedOrChanged(entry)) {
                String contentHash = TrustManager.computeContentHash(path);
                TrustConfirmationDialog.TrustResult trustResult =
                    TrustConfirmationDialog.confirm(this, path, contentHash);
                if (!trustResult.confirmed()) {
                    // User cancelled, skip this file
                    continue;
                }
                if (trustResult.trust()) {
                    TrustManager.trust(entry, path);
                    // Update persisted state
                    AppPreferences.saveRuleFiles(entries);
                }
            }

            // Check if file changed since last trust
            if (entry.isEnabled() && entry.isTrusted()) {
                boolean stillTrusted = TrustManager.isTrusted(entry);
                if (!stillTrusted) {
                    // Content changed since last trust
                    TrustManager.revoke(entry);
                    AppPreferences.saveRuleFiles(entries);
                    String contentHash = TrustManager.computeContentHash(path);
                    TrustConfirmationDialog.TrustResult trustResult =
                        TrustConfirmationDialog.confirm(this, path, contentHash);
                    if (!trustResult.confirmed()) continue;
                    if (trustResult.trust()) {
                        TrustManager.trust(entry, path);
                        AppPreferences.saveRuleFiles(entries);
                    }
                }
            }

            refs.add(new RuleSetReference(path, entry.isEnabled()));
        }
        return refs;
    }

    // --- IlivalidatorFacade.RunListener ---

    @Override
    public void onStarted() {
        SwingUtilities.invokeLater(() -> {
            validationPanel.setRunning(true);
            resultPanel.setRunning();
            statusBar.setText(UiText.get("status.running"));
            if (mainSplitPane != null) {
                mainSplitPane.resetToPreferredSizes();
            }
        });
    }

    @Override
    public void onProgress(String status) {
        SwingUtilities.invokeLater(() -> statusBar.setText(status));
    }

    @Override
    public void onCompleted(ValidationRunResult result) {
        SwingUtilities.invokeLater(() -> {
            resultPanel.setResult(result);
            if (!result.groovyDiagnostics().isEmpty()) {
                resultPanel.setGroovyDiagnostics(result.groovyDiagnostics());
            }
            validationPanel.setRunning(false);
            statusBar.setText(UiText.get("status.ready"));
            // Resize lower pane to its new preferred size (may grow/shrink after validation)
            if (mainSplitPane != null) {
                mainSplitPane.resetToPreferredSizes();
            }

            // Save rule file state after successful validation
            AppPreferences.saveRuleFiles(groovyRulesPanel.getEntries());
        });
    }

    @Override
    public void onError(Exception exception) {
        SwingUtilities.invokeLater(() -> {
            if (exception instanceof IlivalidatorFacade.FacadeException fe) {
                DiagnosticsPanel.show(this, fe.diagnostics(), List.of());
            }
            resultPanel.setError(exception.getMessage());
            validationPanel.setRunning(false);
            statusBar.setText("Fehler: " + exception.getMessage());
            if (mainSplitPane != null) {
                mainSplitPane.resetToPreferredSizes();
            }

            // Save rule file state even on validation error
            AppPreferences.saveRuleFiles(groovyRulesPanel.getEntries());
        });
    }
}
