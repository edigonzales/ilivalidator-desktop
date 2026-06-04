package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.core.ValidationOptions;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Modal dialog for all advanced validation options.
 * Organized in tabs: General | References | Transfer Scope | Geometry/ITF | Logging | Advanced.
 */
public class ValidationOptionsDialog extends JDialog {

    private boolean saved = false;
    private ValidationOptions resultOptions;

    // --- Tab 1: General ---
    private final JCheckBox forceTypeValidationCheck;
    private final JCheckBox disableConstraintValidationCheck;
    private final JCheckBox disableAreaValidationCheck;
    private final JCheckBox multiplicityOffCheck;
    private final JCheckBox singlePassCheck;

    // --- Tab 2: References ---
    private final JCheckBox allObjectsAccessibleCheck;
    private final DefaultListModel<String> refDataModel;
    private final DefaultListModel<String> refMappingModel;
    private JList<String> refDataList;
    private JList<String> refMappingList;
    private final JTextField scopeField;

    // --- Tab 3: Transfer Scope ---
    private final JTextField mandatoryBasketsField;
    private final JTextField optionalBasketsField;
    private final JTextField bannedBasketsField;

    // --- Tab 4: Geometry / ITF ---
    private final JCheckBox skipPolygonBuildingCheck;
    private final JCheckBox allowItfAreaHolesCheck;
    private final JCheckBox simpleBoundaryCheck;

    // --- Tab 5: Logging ---
    private final JCheckBox textLogCheck;
    private final JTextField textLogField;
    private final JCheckBox xtfLogCheck;
    private final JTextField xtfLogField;
    private final JCheckBox csvLogCheck;
    private final JTextField csvLogField;
    private final JCheckBox logTimeCheck;
    private final JCheckBox verboseCheck;
    private final JCheckBox traceCheck;

    // --- Tab 6: Advanced ---
    private final JTextArea runtimeParamsArea;
    private final JTextField pluginFolderField;

    public ValidationOptionsDialog(Frame owner) {
        super(owner, UiText.get("dialog.options.title"), true);
        resultOptions = new ValidationOptions();

        // Initialize all components
        forceTypeValidationCheck = new JCheckBox(UiText.get("option.forceTypeValidation"));
        disableConstraintValidationCheck = new JCheckBox(UiText.get("option.disableConstraintValidation"));
        disableAreaValidationCheck = new JCheckBox(UiText.get("option.disableAreaValidation"));
        multiplicityOffCheck = new JCheckBox(UiText.get("option.multiplicityOff"));
        singlePassCheck = new JCheckBox(UiText.get("option.singlePass"));

        allObjectsAccessibleCheck = new JCheckBox(UiText.get("option.allObjectsAccessible"));
        refDataModel = new DefaultListModel<>();
        refMappingModel = new DefaultListModel<>();
        scopeField = new JTextField(20);

        mandatoryBasketsField = new JTextField(30);
        optionalBasketsField = new JTextField(30);
        bannedBasketsField = new JTextField(30);

        skipPolygonBuildingCheck = new JCheckBox(UiText.get("option.skipPolygonBuilding"));
        allowItfAreaHolesCheck = new JCheckBox(UiText.get("option.allowItfAreaHoles"));
        simpleBoundaryCheck = new JCheckBox(UiText.get("option.simpleBoundary"));

        textLogCheck = new JCheckBox(UiText.get("option.logfile"));
        textLogField = new JTextField(30);
        xtfLogCheck = new JCheckBox(UiText.get("option.xtflog"));
        xtfLogField = new JTextField(30);
        csvLogCheck = new JCheckBox(UiText.get("option.csvlog"));
        csvLogField = new JTextField(30);
        logTimeCheck = new JCheckBox(UiText.get("option.logtime"));
        verboseCheck = new JCheckBox(UiText.get("option.verbose"));
        traceCheck = new JCheckBox(UiText.get("option.trace"));

        runtimeParamsArea = new JTextArea(4, 30);
        pluginFolderField = new JTextField(30);

        initialize();
    }

    private void initialize() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setSize(680, 520);
        setMinimumSize(new Dimension(560, 420));
        setLocationRelativeTo(getOwner());

        JPanel panel = new JPanel(new MigLayout("insets 16 16 16 16, fill, wrap",
            "[grow]", "[grow][]"));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab(UiText.get("tab.general"), buildGeneralTab());
        tabs.addTab(UiText.get("tab.references"), buildReferencesTab());
        tabs.addTab(UiText.get("tab.transferScope"), buildTransferScopeTab());
        tabs.addTab(UiText.get("tab.geometry"), buildGeometryTab());
        tabs.addTab(UiText.get("tab.logging"), buildLoggingTab());
        tabs.addTab(UiText.get("tab.advancedOptions"), buildAdvancedTab());

        panel.add(tabs, "cell 0 0, grow");

        // Bottom buttons
        JPanel bottom = new JPanel(new MigLayout("insets 8 0 0 0, fillx", "[grow][][]", "[]"));

        JButton resetButton = new JButton(UiText.get("button.resetOptions"));
        resetButton.addActionListener(e -> resetToDefaults());
        bottom.add(resetButton, "cell 0 0, align left");

        JButton okButton = new JButton(UiText.get("button.ok"));
        okButton.addActionListener(e -> {
            saved = true;
            resultOptions = collectOptions();
            dispose();
        });
        bottom.add(okButton, "cell 1 0");

        JButton cancelButton = new JButton(UiText.get("button.cancel"));
        cancelButton.addActionListener(e -> dispose());
        bottom.add(cancelButton, "cell 2 0");

        panel.add(bottom, "cell 0 1, growx");
        setContentPane(panel);

        // Wire checkboxes to enable/disable file fields
        textLogCheck.addActionListener(e -> textLogField.setEnabled(textLogCheck.isSelected()));
        xtfLogCheck.addActionListener(e -> xtfLogField.setEnabled(xtfLogCheck.isSelected()));
        csvLogCheck.addActionListener(e -> csvLogField.setEnabled(csvLogCheck.isSelected()));
    }

    // ===== Tab builders =====

    private JPanel buildGeneralTab() {
        JPanel p = new JPanel(new MigLayout("insets 8, fillx, wrap", "[][grow]", "[][][][][][][grow]"));
        p.add(new JLabel(UiText.get("dialog.options.generalHint")), "cell 0 0, span 2, wrap");

        p.add(forceTypeValidationCheck,      "cell 0 1, span 2");
        p.add(disableConstraintValidationCheck,"cell 0 2, span 2");
        p.add(disableAreaValidationCheck,     "cell 0 3, span 2");
        p.add(multiplicityOffCheck,           "cell 0 4, span 2");
        p.add(singlePassCheck,                "cell 0 5, span 2");
        p.add(Box.createVerticalGlue(),       "cell 0 6, span 2, grow");
        return p;
    }

    private JPanel buildReferencesTab() {
        JPanel p = new JPanel(new MigLayout("insets 8, fillx, wrap",
            "[][grow][]", "[][][][][][][grow]"));

        p.add(allObjectsAccessibleCheck, "cell 0 0, span 3");

        p.add(new JLabel(UiText.get("option.refdata")), "cell 0 1");
        refDataList = new JList<>(refDataModel);
        refDataList.setVisibleRowCount(3);
        JScrollPane refDataScroll = new JScrollPane(refDataList);
        refDataScroll.setPreferredSize(new Dimension(300, 60));
        p.add(refDataScroll, "cell 1 1, growx");
        JPanel refDataBtns = makeListButtonPanel(refDataModel, refDataList,
            UiText.get("dialog.refdata.prompt"), UiText.get("dialog.refdata.default"));
        p.add(refDataBtns, "cell 2 1, aligny top");

        p.add(new JLabel(UiText.get("option.refmapping")), "cell 0 2");
        refMappingList = new JList<>(refMappingModel);
        refMappingList.setVisibleRowCount(3);
        JScrollPane refMapScroll = new JScrollPane(refMappingList);
        refMapScroll.setPreferredSize(new Dimension(300, 60));
        p.add(refMapScroll, "cell 1 2, growx");
        JPanel refMapBtns = makeListButtonPanel(refMappingModel, refMappingList,
            UiText.get("dialog.refmapping.prompt"), UiText.get("dialog.refmapping.default"));
        p.add(refMapBtns, "cell 2 2, aligny top");

        p.add(new JLabel(UiText.get("option.scope")), "cell 0 3");
        p.add(scopeField, "cell 1 3, growx");

        p.add(Box.createVerticalGlue(), "cell 0 4, span 3, grow");
        return p;
    }

    private JPanel makeListButtonPanel(DefaultListModel<String> model, JList<String> list,
                                       String addPrompt, String addDefault) {
        JPanel btns = new JPanel(new MigLayout("wrap", "[fill]", "[][]"));
        JButton addBtn = new JButton(UiText.get("button.add"));
        addBtn.addActionListener(e -> {
            String input = JOptionPane.showInputDialog(this, addPrompt, addDefault);
            if (input != null && !input.isBlank()) model.addElement(input.trim());
        });
        btns.add(addBtn, "cell 0 0");
        JButton remBtn = new JButton(UiText.get("button.remove"));
        remBtn.addActionListener(e -> {
            int[] sel = list.getSelectedIndices();
            for (int i = sel.length - 1; i >= 0; i--) model.remove(sel[i]);
        });
        btns.add(remBtn, "cell 0 1");
        return btns;
    }

    private JPanel buildTransferScopeTab() {
        JPanel p = new JPanel(new MigLayout("insets 8, fillx, wrap",
            "[][grow]", "[][][][][grow]"));
        p.add(new JLabel(UiText.get("dialog.options.scopeHint")), "cell 0 0, span 2, wrap");

        p.add(new JLabel(UiText.get("option.mandatoryBaskets")), "cell 0 1");
        mandatoryBasketsField.setToolTipText(UiText.get("tooltip.baskets"));
        p.add(mandatoryBasketsField, "cell 1 1, growx");

        p.add(new JLabel(UiText.get("option.optionalBaskets")), "cell 0 2");
        optionalBasketsField.setToolTipText(UiText.get("tooltip.baskets"));
        p.add(optionalBasketsField, "cell 1 2, growx");

        p.add(new JLabel(UiText.get("option.bannedBaskets")), "cell 0 3");
        bannedBasketsField.setToolTipText(UiText.get("tooltip.baskets"));
        p.add(bannedBasketsField, "cell 1 3, growx");

        p.add(Box.createVerticalGlue(), "cell 0 4, span 2, grow");
        return p;
    }

    private JPanel buildGeometryTab() {
        JPanel p = new JPanel(new MigLayout("insets 8, fillx, wrap", "[][grow]", "[][][][][grow]"));
        p.add(new JLabel(UiText.get("dialog.options.geometryHint")), "cell 0 0, span 2, wrap");

        p.add(skipPolygonBuildingCheck, "cell 0 1, span 2");
        p.add(allowItfAreaHolesCheck,   "cell 0 2, span 2");
        p.add(simpleBoundaryCheck,      "cell 0 3, span 2");
        p.add(Box.createVerticalGlue(), "cell 0 4, span 2, grow");
        return p;
    }

    private JPanel buildLoggingTab() {
        JPanel p = new JPanel(new MigLayout("insets 8, fillx, wrap",
            "[][grow][]", "[][][][][][][][][grow]"));

        p.add(textLogCheck, "cell 0 0");
        textLogField.setEditable(false);
        p.add(textLogField, "cell 1 0, growx");
        JButton textLogBtn = new JButton(UiText.get("button.choose"));
        textLogBtn.addActionListener(e -> chooseSaveFile(textLogField));
        p.add(textLogBtn, "cell 2 0");

        p.add(xtfLogCheck, "cell 0 1");
        xtfLogField.setEditable(false);
        p.add(xtfLogField, "cell 1 1, growx");
        JButton xtfLogBtn = new JButton(UiText.get("button.choose"));
        xtfLogBtn.addActionListener(e -> chooseSaveFile(xtfLogField));
        p.add(xtfLogBtn, "cell 2 1");

        p.add(csvLogCheck, "cell 0 2");
        csvLogField.setEditable(false);
        p.add(csvLogField, "cell 1 2, growx");
        JButton csvLogBtn = new JButton(UiText.get("button.choose"));
        csvLogBtn.addActionListener(e -> chooseSaveFile(csvLogField));
        p.add(csvLogBtn, "cell 2 2");

        p.add(logTimeCheck, "cell 0 3, span 3");
        p.add(verboseCheck, "cell 0 4, span 3");
        p.add(traceCheck,   "cell 0 5, span 3");

        p.add(Box.createVerticalGlue(), "cell 0 6, span 3, grow");
        return p;
    }

    private JPanel buildAdvancedTab() {
        JPanel p = new JPanel(new MigLayout("insets 8, fillx, wrap",
            "[][grow][]", "[][][][][grow]"));

        p.add(new JLabel(UiText.get("option.runtimeParams")), "cell 0 0, aligny top");
        runtimeParamsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        runtimeParamsArea.setLineWrap(true);
        runtimeParamsArea.setToolTipText(UiText.get("tooltip.runtimeParams"));
        p.add(new JScrollPane(runtimeParamsArea), "cell 1 0, growx, h 80!");

        p.add(new JLabel(UiText.get("option.pluginFolder")), "cell 0 1");
        pluginFolderField.setEditable(false);
        p.add(pluginFolderField, "cell 1 1, growx");
        JButton pluginBtn = new JButton(UiText.get("button.choose"));
        pluginBtn.addActionListener(e -> chooseFolder(pluginFolderField));
        p.add(pluginBtn, "cell 2 1");

        p.add(Box.createVerticalGlue(), "cell 0 2, span 3, grow");
        return p;
    }

    // ===== Actions =====

    private void chooseSaveFile(JTextField target) {
        JFileChooser chooser = new JFileChooser();
        int result = chooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void chooseFolder(JTextField target) {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void resetToDefaults() {
        forceTypeValidationCheck.setSelected(false);
        disableConstraintValidationCheck.setSelected(false);
        disableAreaValidationCheck.setSelected(false);
        multiplicityOffCheck.setSelected(false);
        singlePassCheck.setSelected(false);

        allObjectsAccessibleCheck.setSelected(false);
        refDataModel.clear();
        refMappingModel.clear();
        scopeField.setText("");

        mandatoryBasketsField.setText("");
        optionalBasketsField.setText("");
        bannedBasketsField.setText("");

        skipPolygonBuildingCheck.setSelected(false);
        allowItfAreaHolesCheck.setSelected(false);
        simpleBoundaryCheck.setSelected(false);

        textLogCheck.setSelected(false);
        textLogField.setText("");
        textLogField.setEnabled(false);
        xtfLogCheck.setSelected(false);
        xtfLogField.setText("");
        xtfLogField.setEnabled(false);
        csvLogCheck.setSelected(false);
        csvLogField.setText("");
        csvLogField.setEnabled(false);
        logTimeCheck.setSelected(false);
        verboseCheck.setSelected(false);
        traceCheck.setSelected(false);

        runtimeParamsArea.setText("");
        pluginFolderField.setText("");
    }

    // ===== Collect options from UI =====

    private ValidationOptions collectOptions() {
        ValidationOptions o = new ValidationOptions();

        o.forceTypeValidation = forceTypeValidationCheck.isSelected();
        o.disableConstraintValidation = disableConstraintValidationCheck.isSelected();
        o.disableAreaValidation = disableAreaValidationCheck.isSelected();
        o.multiplicityOff = multiplicityOffCheck.isSelected();
        o.singlePass = singlePassCheck.isSelected();

        o.allObjectsAccessible = allObjectsAccessibleCheck.isSelected();
        o.referenceData = toList(refDataModel);
        o.referenceMappings = toList(refMappingModel);
        o.validationScope = scopeField.getText().trim();

        o.mandatoryBaskets = splitSemicolon(mandatoryBasketsField.getText());
        o.optionalBaskets = splitSemicolon(optionalBasketsField.getText());
        o.bannedBaskets = splitSemicolon(bannedBasketsField.getText());

        o.skipPolygonBuilding = skipPolygonBuildingCheck.isSelected();
        o.allowItfAreaHoles = allowItfAreaHolesCheck.isSelected();
        o.simpleBoundary = simpleBoundaryCheck.isSelected();

        o.textLogFile = textLogCheck.isSelected() ? textLogField.getText().trim() : "";
        o.logTime = logTimeCheck.isSelected();
        o.xtfLogFile = xtfLogCheck.isSelected() ? xtfLogField.getText().trim() : "";
        o.csvLogFile = csvLogCheck.isSelected() ? csvLogField.getText().trim() : "";
        o.verbose = verboseCheck.isSelected();
        o.trace = traceCheck.isSelected();

        o.runtimeParameters = parseRuntimeParams(runtimeParamsArea.getText());
        o.pluginFolder = pluginFolderField.getText().trim();

        return o;
    }

    // ===== Apply options to UI =====

    public void setOptions(ValidationOptions o) {
        if (o == null) return;

        forceTypeValidationCheck.setSelected(o.forceTypeValidation);
        disableConstraintValidationCheck.setSelected(o.disableConstraintValidation);
        disableAreaValidationCheck.setSelected(o.disableAreaValidation);
        multiplicityOffCheck.setSelected(o.multiplicityOff);
        singlePassCheck.setSelected(o.singlePass);

        allObjectsAccessibleCheck.setSelected(o.allObjectsAccessible);
        refDataModel.clear();
        if (o.referenceData != null) o.referenceData.forEach(refDataModel::addElement);
        refMappingModel.clear();
        if (o.referenceMappings != null) o.referenceMappings.forEach(refMappingModel::addElement);
        scopeField.setText(o.validationScope);

        mandatoryBasketsField.setText(o.mandatoryBaskets != null ? String.join(";", o.mandatoryBaskets) : "");
        optionalBasketsField.setText(o.optionalBaskets != null ? String.join(";", o.optionalBaskets) : "");
        bannedBasketsField.setText(o.bannedBaskets != null ? String.join(";", o.bannedBaskets) : "");

        skipPolygonBuildingCheck.setSelected(o.skipPolygonBuilding);
        allowItfAreaHolesCheck.setSelected(o.allowItfAreaHoles);
        simpleBoundaryCheck.setSelected(o.simpleBoundary);

        boolean hasTextLog = o.textLogFile != null && !o.textLogFile.isBlank();
        textLogCheck.setSelected(hasTextLog);
        textLogField.setText(hasTextLog ? o.textLogFile : "");
        textLogField.setEnabled(hasTextLog);

        boolean hasXtfLog = o.xtfLogFile != null && !o.xtfLogFile.isBlank();
        xtfLogCheck.setSelected(hasXtfLog);
        xtfLogField.setText(hasXtfLog ? o.xtfLogFile : "");
        xtfLogField.setEnabled(hasXtfLog);

        boolean hasCsvLog = o.csvLogFile != null && !o.csvLogFile.isBlank();
        csvLogCheck.setSelected(hasCsvLog);
        csvLogField.setText(hasCsvLog ? o.csvLogFile : "");
        csvLogField.setEnabled(hasCsvLog);

        logTimeCheck.setSelected(o.logTime);
        verboseCheck.setSelected(o.verbose);
        traceCheck.setSelected(o.trace);

        runtimeParamsArea.setText(formatRuntimeParams(o.runtimeParameters));
        pluginFolderField.setText(o.pluginFolder);
    }

    // ===== Getters =====

    public boolean wasSaved() {
        return saved;
    }

    public ValidationOptions getOptions() {
        return resultOptions;
    }

    // ===== Helpers =====

    private List<String> toList(DefaultListModel<String> model) {
        List<String> list = new ArrayList<>();
        for (int i = 0; i < model.size(); i++) list.add(model.get(i));
        return list;
    }

    private List<String> splitSemicolon(String text) {
        if (text == null || text.isBlank()) return new ArrayList<>();
        return new ArrayList<>(List.of(text.split(";")));
    }

    private java.util.Map<String, String> parseRuntimeParams(String text) {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        if (text == null || text.isBlank()) return map;
        for (String line : text.split("[;\n]")) {
            line = line.trim();
            if (line.isEmpty()) continue;
            int eq = line.indexOf('=');
            if (eq > 0) {
                map.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
            }
        }
        return map;
    }

    private String formatRuntimeParams(java.util.Map<String, String> map) {
        if (map == null || map.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (java.util.Map.Entry<String, String> e : map.entrySet()) {
            sb.append(e.getKey()).append("=").append(e.getValue()).append("\n");
        }
        return sb.toString();
    }
}
