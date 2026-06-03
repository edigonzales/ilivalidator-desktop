package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Collapsible panel for advanced / expert validation options.
 *
 * <p>Sections:</p>
 * <ul>
 *   <li>Reference data</li>
 *   <li>Checks (forceTypeValidation, disableAreaValidation, disableConstraintValidation, multiplicityOff, singlePass)</li>
 *   <li>ITF / XTF / Geometry</li>
 *   <li>Basket scope</li>
 *   <li>Runtime parameters</li>
 *   <li>Plugin folder</li>
 *   <li>Logging</li>
 * </ul>
 */
public class AdvancedOptionsPanel extends JPanel {

    // --- Reference data ---
    private final DefaultListModel<String> refDataModel = new DefaultListModel<>();
    private JList<String> refDataList;
    private final DefaultListModel<String> refMappingModel = new DefaultListModel<>();
    private JList<String> refMappingList;
    private final JTextField scopeField = new JTextField(20);
    private final JCheckBox allObjectsAccessibleCheck = new JCheckBox(UiText.get("option.allObjectsAccessible"));

    // --- Checks ---
    private final JCheckBox forceTypeValidationCheck = new JCheckBox(UiText.get("option.forceTypeValidation"));
    private final JCheckBox disableAreaValidationCheck = new JCheckBox(UiText.get("option.disableAreaValidation"));
    private final JCheckBox disableConstraintValidationCheck = new JCheckBox(UiText.get("option.disableConstraintValidation"));
    private final JCheckBox multiplicityOffCheck = new JCheckBox(UiText.get("option.multiplicityOff"));
    private final JCheckBox singlePassCheck = new JCheckBox(UiText.get("option.singlePass"));

    // --- ITF / XTF / Geometry ---
    private final JCheckBox skipPolygonBuildingCheck = new JCheckBox(UiText.get("option.skipPolygonBuilding"));
    private final JCheckBox allowItfAreaHolesCheck = new JCheckBox(UiText.get("option.allowItfAreaHoles"));
    private final JCheckBox simpleBoundaryCheck = new JCheckBox(UiText.get("option.simpleBoundary"));

    // --- Basket scope ---
    private final JTextField mandatoryBasketsField = new JTextField(30);
    private final JTextField optionalBasketsField = new JTextField(30);
    private final JTextField bannedBasketsField = new JTextField(30);

    // --- Runtime parameters ---
    private final JTextArea runtimeParamsArea = new JTextArea(3, 30);

    // --- Plugin folder ---
    private final JTextField pluginFolderField = new JTextField(30);

    // --- Logging ---
    private final JTextField textLogField = new JTextField(30);
    private final JCheckBox logTimeCheck = new JCheckBox(UiText.get("option.logtime"));
    private final JTextField xtfLogField = new JTextField(30);
    private final JTextField csvLogField = new JTextField(30);
    private final JCheckBox verboseCheck = new JCheckBox(UiText.get("option.verbose"));
    private final JCheckBox traceCheck = new JCheckBox(UiText.get("option.trace"));

    private Consumer<Boolean> onVisibilityChanged;

    public AdvancedOptionsPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx, wrap",
            "[][grow][]",
            null));
        setBorder(BorderFactory.createTitledBorder(UiText.get("options.title")));
        initialize();
    }

    private void initialize() {
        int row = 0;

        // ===== Reference Data =====
        addSectionTitle(UiText.get("options.reference"), row++);
        addRefDataSection(row); row += 5;

        addSeparator(row++);

        // ===== Checks =====
        addSectionTitle(UiText.get("options.checks"), row++);
        add(disableAreaValidationCheck, "cell 0 " + (row++) + ", span 2");
        add(disableConstraintValidationCheck, "cell 0 " + (row++) + ", span 2");
        add(multiplicityOffCheck, "cell 0 " + (row++) + ", span 2");
        add(forceTypeValidationCheck, "cell 0 " + (row++) + ", span 2");
        add(singlePassCheck, "cell 0 " + (row++) + ", span 2");

        addSeparator(row++);

        // ===== ITF / XTF / Geometry =====
        addSectionTitle(UiText.get("options.geometry"), row++);
        add(skipPolygonBuildingCheck, "cell 0 " + (row++) + ", span 2");
        add(allowItfAreaHolesCheck, "cell 0 " + (row++) + ", span 2");
        add(simpleBoundaryCheck, "cell 0 " + (row++) + ", span 2");

        addSeparator(row++);

        // ===== Basket scope =====
        addSectionTitle(UiText.get("options.baskets"), row++);
        add(new JLabel(UiText.get("option.mandatoryBaskets")), "cell 0 " + (row));
        mandatoryBasketsField.setToolTipText(UiText.get("tooltip.baskets"));
        add(mandatoryBasketsField, "cell 1 " + (row++) + ", growx");

        add(new JLabel(UiText.get("option.optionalBaskets")), "cell 0 " + (row));
        optionalBasketsField.setToolTipText(UiText.get("tooltip.baskets"));
        add(optionalBasketsField, "cell 1 " + (row++) + ", growx");

        add(new JLabel(UiText.get("option.bannedBaskets")), "cell 0 " + (row));
        bannedBasketsField.setToolTipText(UiText.get("tooltip.baskets"));
        add(bannedBasketsField, "cell 1 " + (row++) + ", growx");

        addSeparator(row++);

        // ===== Runtime parameters =====
        addSectionTitle(UiText.get("options.runtime"), row++);
        add(new JLabel(UiText.get("option.runtimeParams")), "cell 0 " + (row));
        runtimeParamsArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        runtimeParamsArea.setLineWrap(true);
        runtimeParamsArea.setToolTipText(UiText.get("tooltip.runtimeParams"));
        add(new JScrollPane(runtimeParamsArea), "cell 1 " + (row++) + ", growx, h 60!");

        addSeparator(row++);

        // ===== Plugin folder =====
        addSectionTitle(UiText.get("options.plugins"), row++);
        add(new JLabel(UiText.get("option.pluginFolder")), "cell 0 " + (row));
        pluginFolderField.setEditable(false);
        add(pluginFolderField, "cell 1 " + (row) + ", growx");
        JButton pluginChooseBtn = new JButton(UiText.get("button.choose"));
        pluginChooseBtn.addActionListener(e -> chooseFolder(pluginFolderField));
        add(pluginChooseBtn, "cell 2 " + (row++) + "");

        addSeparator(row++);

        // ===== Logging =====
        addSectionTitle(UiText.get("options.logging"), row++);
        addLogRow(UiText.get("option.logfile"), textLogField, row++);
        addLogRow(UiText.get("option.xtflog"), xtfLogField, row++);
        addLogRow(UiText.get("option.csvlog"), csvLogField, row++);
        add(logTimeCheck, "cell 0 " + (row++) + ", span 2");
        add(verboseCheck, "cell 0 " + (row++) + ", span 2");
        add(traceCheck, "cell 0 " + (row++) + ", span 2");
    }

    // --- Helper methods ---

    private void addSectionTitle(String text, int row) {
        JLabel label = new JLabel(text);
        label.setFont(label.getFont().deriveFont(Font.BOLD));
        add(label, "cell 0 " + row + ", span 3, wrap");
    }

    private void addSeparator(int row) {
        add(new JSeparator(), "cell 0 " + row + ", span 3, growx, gapy 8");
    }

    private void addRefDataSection(int startRow) {
        // Reference data files
        int row = startRow;
        add(new JLabel(UiText.get("option.refdata")), "cell 0 " + (row++));
        refDataList = new JList<>(refDataModel);
        refDataList.setVisibleRowCount(2);
        JScrollPane refDataScroll = new JScrollPane(refDataList);
        refDataScroll.setPreferredSize(new Dimension(300, 50));
        add(refDataScroll, "cell 1 " + (row - 1) + ", growx");

        JPanel refDataButtons = new JPanel(new MigLayout("wrap", "[fill]", "[][]"));
        JButton addRefDataBtn = new JButton(UiText.get("button.add"));
        addRefDataBtn.addActionListener(e -> addRefData());
        refDataButtons.add(addRefDataBtn, "cell 0 0");
        JButton removeRefDataBtn = new JButton(UiText.get("button.remove"));
        removeRefDataBtn.addActionListener(e -> removeRefData());
        refDataButtons.add(removeRefDataBtn, "cell 0 1");
        add(refDataButtons, "cell 2 " + (row - 1) + ", aligny top");

        // Ref mapping files
        add(new JLabel(UiText.get("option.refmapping")), "cell 0 " + (row++));
        refMappingList = new JList<>(refMappingModel);
        refMappingList.setVisibleRowCount(2);
        JScrollPane refMappingScroll = new JScrollPane(refMappingList);
        refMappingScroll.setPreferredSize(new Dimension(300, 50));
        add(refMappingScroll, "cell 1 " + (row - 1) + ", growx");

        JPanel refMapButtons = new JPanel(new MigLayout("wrap", "[fill]", "[][]"));
        JButton addRefMapBtn = new JButton(UiText.get("button.add"));
        addRefMapBtn.addActionListener(e -> addRefMapping());
        refMapButtons.add(addRefMapBtn, "cell 0 0");
        JButton removeRefMapBtn = new JButton(UiText.get("button.remove"));
        removeRefMapBtn.addActionListener(e -> removeRefMapping());
        refMapButtons.add(removeRefMapBtn, "cell 0 1");
        add(refMapButtons, "cell 2 " + (row - 1) + ", aligny top");

        // Scope
        add(new JLabel(UiText.get("option.scope")), "cell 0 " + (row));
        scopeField.setToolTipText(UiText.get("tooltip.scope"));
        add(scopeField, "cell 1 " + (row++) + ", growx");

        // allObjectsAccessible
        allObjectsAccessibleCheck.setToolTipText(UiText.get("tooltip.allObjectsAccessible"));
        add(allObjectsAccessibleCheck, "cell 0 " + (row++) + ", span 2");
    }

    private void addLogRow(String label, JTextField field, int row) {
        add(new JLabel(label), "cell 0 " + row);
        field.setEditable(false);
        add(field, "cell 1 " + row + ", growx");
        JButton btn = new JButton(UiText.get("button.choose"));
        btn.addActionListener(e -> chooseSaveFile(field));
        add(btn, "cell 2 " + row);
    }

    // --- Actions ---

    private void addRefData() {
        String input = JOptionPane.showInputDialog(this,
            UiText.get("dialog.refdata.prompt"),
            UiText.get("dialog.refdata.default"));
        if (input != null && !input.isBlank()) {
            refDataModel.addElement(input.trim());
        }
    }

    private void removeRefData() {
        int[] sel = refDataList.getSelectedIndices();
        for (int i = sel.length - 1; i >= 0; i--) {
            refDataModel.remove(sel[i]);
        }
    }

    private void addRefMapping() {
        String input = JOptionPane.showInputDialog(this,
            UiText.get("dialog.refmapping.prompt"),
            UiText.get("dialog.refmapping.default"));
        if (input != null && !input.isBlank()) {
            refMappingModel.addElement(input.trim());
        }
    }

    private void removeRefMapping() {
        int[] sel = refMappingList.getSelectedIndices();
        for (int i = sel.length - 1; i >= 0; i--) {
            refMappingModel.remove(sel[i]);
        }
    }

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

    // --- Getters for MainFrame ---

    public List<String> getReferenceData() {
        return toList(refDataModel);
    }

    public List<String> getReferenceMappings() {
        return toList(refMappingModel);
    }

    public String getValidationScope() {
        return scopeField.getText().trim();
    }

    public boolean isAllObjectsAccessible() {
        return allObjectsAccessibleCheck.isSelected();
    }

    // Checks
    public boolean isForceTypeValidation() { return forceTypeValidationCheck.isSelected(); }
    public boolean isDisableAreaValidation() { return disableAreaValidationCheck.isSelected(); }
    public boolean isDisableConstraintValidation() { return disableConstraintValidationCheck.isSelected(); }
    public boolean isMultiplicityOff() { return multiplicityOffCheck.isSelected(); }
    public boolean isSinglePass() { return singlePassCheck.isSelected(); }

    // Geometry
    public boolean isSkipPolygonBuilding() { return skipPolygonBuildingCheck.isSelected(); }
    public boolean isAllowItfAreaHoles() { return allowItfAreaHolesCheck.isSelected(); }
    public boolean isSimpleBoundary() { return simpleBoundaryCheck.isSelected(); }

    // Baskets
    public List<String> getMandatoryBaskets() {
        return splitSemicolon(mandatoryBasketsField.getText());
    }

    public List<String> getOptionalBaskets() {
        return splitSemicolon(optionalBasketsField.getText());
    }

    public List<String> getBannedBaskets() {
        return splitSemicolon(bannedBasketsField.getText());
    }

    // Runtime
    public java.util.Map<String, String> getRuntimeParameters() {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        String text = runtimeParamsArea.getText().trim();
        if (text.isEmpty()) return map;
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

    // Plugin
    public String getPluginFolder() {
        return pluginFolderField.getText().trim();
    }

    // Logging
    public String getTextLogFile() { return textLogField.getText().trim(); }
    public boolean isLogTime() { return logTimeCheck.isSelected(); }
    public String getXtfLogFile() { return xtfLogField.getText().trim(); }
    public String getCsvLogFile() { return csvLogField.getText().trim(); }
    public boolean isVerbose() { return verboseCheck.isSelected(); }
    public boolean isTrace() { return traceCheck.isSelected(); }

    // --- Helpers ---

    private List<String> toList(DefaultListModel<String> model) {
        List<String> list = new ArrayList<>();
        for (int i = 0; i < model.size(); i++) {
            list.add(model.get(i));
        }
        return list;
    }

    private List<String> splitSemicolon(String text) {
        if (text == null || text.isBlank()) return new ArrayList<>();
        return new ArrayList<>(List.of(text.split(";")));
    }

    // --- Setters for profile loading ---

    public void setReferenceData(List<String> list) {
        refDataModel.clear();
        if (list != null) {
            for (String s : list) refDataModel.addElement(s);
        }
    }

    public void setReferenceMappings(List<String> list) {
        refMappingModel.clear();
        if (list != null) {
            for (String s : list) refMappingModel.addElement(s);
        }
    }

    public void setValidationScope(String scope) {
        scopeField.setText(scope != null ? scope : "");
    }

    public void setAllObjectsAccessible(boolean value) {
        allObjectsAccessibleCheck.setSelected(value);
    }

    public void setForceTypeValidation(boolean value) { forceTypeValidationCheck.setSelected(value); }
    public void setDisableAreaValidation(boolean value) { disableAreaValidationCheck.setSelected(value); }
    public void setDisableConstraintValidation(boolean value) { disableConstraintValidationCheck.setSelected(value); }
    public void setMultiplicityOff(boolean value) { multiplicityOffCheck.setSelected(value); }
    public void setSinglePass(boolean value) { singlePassCheck.setSelected(value); }

    public void setSkipPolygonBuilding(boolean value) { skipPolygonBuildingCheck.setSelected(value); }
    public void setAllowItfAreaHoles(boolean value) { allowItfAreaHolesCheck.setSelected(value); }
    public void setSimpleBoundary(boolean value) { simpleBoundaryCheck.setSelected(value); }

    public void setMandatoryBaskets(List<String> list) {
        mandatoryBasketsField.setText(list != null ? String.join(";", list) : "");
    }

    public void setOptionalBaskets(List<String> list) {
        optionalBasketsField.setText(list != null ? String.join(";", list) : "");
    }

    public void setBannedBaskets(List<String> list) {
        bannedBasketsField.setText(list != null ? String.join(";", list) : "");
    }

    public void setRuntimeParameters(java.util.Map<String, String> map) {
        if (map == null || map.isEmpty()) {
            runtimeParamsArea.setText("");
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (java.util.Map.Entry<String, String> e : map.entrySet()) {
            sb.append(e.getKey()).append("=").append(e.getValue()).append("\n");
        }
        runtimeParamsArea.setText(sb.toString());
    }

    public void setPluginFolder(String folder) {
        pluginFolderField.setText(folder != null ? folder : "");
    }

    public void setTextLogFile(String path) { textLogField.setText(path != null ? path : ""); }
    public void setLogTime(boolean value) { logTimeCheck.setSelected(value); }
    public void setXtfLogFile(String path) { xtfLogField.setText(path != null ? path : ""); }
    public void setCsvLogFile(String path) { csvLogField.setText(path != null ? path : ""); }
    public void setVerbose(boolean value) { verboseCheck.setSelected(value); }
    public void setTrace(boolean value) { traceCheck.setSelected(value); }

    public void setOnVisibilityChanged(Consumer<Boolean> callback) {
        this.onVisibilityChanged = callback;
    }
}
