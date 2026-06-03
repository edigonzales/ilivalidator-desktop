package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.config.AppPreferences;
import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Modal dialog for managing model repositories (--modeldir).
 *
 * <p>Supports local folders, HTTP(S) URLs, and placeholders
 * like {@code %ITF_DIR} and {@code %JAR_DIR}.</p>
 */
public class RepositoryDialog extends JDialog {

    private final DefaultListModel<String> listModel = new DefaultListModel<>();
    private JList<String> repoList;
    private boolean saved = false;

    public RepositoryDialog(Frame owner) {
        super(owner, UiText.get("dialog.repositories.title"), true);
        initialize();
    }

    private void initialize() {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new MigLayout("insets 16 16 16 16, fill, wrap",
            "[grow][]", "[][grow][][]"));

        // Info label
        JLabel info = new JLabel(UiText.get("dialog.repositories.info"));
        info.setFont(info.getFont().deriveFont(Font.ITALIC));
        panel.add(info, "cell 0 0, span 2, wrap");

        // List
        repoList = new JList<>(listModel);
        repoList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        repoList.setVisibleRowCount(6);
        JScrollPane scroll = new JScrollPane(repoList);
        panel.add(scroll, "cell 0 1, grow");

        // Buttons right of list
        JPanel buttonPanel = new JPanel(new MigLayout("wrap", "[fill]", "[][][][]"));
        JButton addButton = new JButton(UiText.get("button.add"));
        addButton.addActionListener(e -> addRepository());
        buttonPanel.add(addButton, "cell 0 0");

        JButton addUrlButton = new JButton(UiText.get("button.addUrl"));
        addUrlButton.addActionListener(e -> addUrl());
        buttonPanel.add(addUrlButton, "cell 0 1");

        JButton removeButton = new JButton(UiText.get("button.remove"));
        removeButton.addActionListener(e -> removeSelected());
        buttonPanel.add(removeButton, "cell 0 2");

        JButton defaultsButton = new JButton(UiText.get("button.defaults"));
        defaultsButton.addActionListener(e -> loadDefaults());
        buttonPanel.add(defaultsButton, "cell 0 3");

        panel.add(buttonPanel, "cell 1 1, aligny top");

        // Standard value hint
        JLabel hint = new JLabel(UiText.get("dialog.repositories.hint"));
        hint.setFont(hint.getFont().deriveFont(Font.ITALIC, 11f));
        panel.add(hint, "cell 0 2, span 2, wrap");

        // OK / Cancel
        JButton okButton = new JButton("OK");
        okButton.addActionListener(e -> {
            saved = true;
            dispose();
        });
        JButton cancelButton = new JButton(UiText.get("button.cancel"));
        cancelButton.addActionListener(e -> dispose());

        JPanel bottom = new JPanel(new MigLayout("insets 8 0 0 0, fillx", "[grow][][]", "[]"));
        bottom.add(new JPanel(), "cell 0 0"); // spacer
        bottom.add(okButton, "cell 1 0");
        bottom.add(cancelButton, "cell 2 0");
        panel.add(bottom, "cell 0 3, span 2, growx");

        setContentPane(panel);
        setSize(520, 380);
        setLocationRelativeTo(getOwner());

        // Load current
        loadFromPreferences();
    }

    private void loadFromPreferences() {
        listModel.clear();
        for (String repo : AppPreferences.getRepositories()) {
            if (!repo.isBlank()) {
                listModel.addElement(repo);
            }
        }
    }

    private void loadDefaults() {
        listModel.clear();
        for (String repo : Arrays.asList("%ITF_DIR", "http://models.interlis.ch/", "%JAR_DIR/ilimodels")) {
            listModel.addElement(repo);
        }
    }

    private void addRepository() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        String lastDir = AppPreferences.getLastDirectory();
        if (!lastDir.isBlank()) {
            chooser.setCurrentDirectory(new File(lastDir));
        }
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            File dir = chooser.getSelectedFile();
            listModel.addElement(dir.getAbsolutePath());
            AppPreferences.saveLastDirectory(dir.getParent());
        }
    }

    private void addUrl() {
        String url = JOptionPane.showInputDialog(this,
            UiText.get("dialog.repositories.urlPrompt"),
            "http://");
        if (url != null && !url.isBlank()) {
            listModel.addElement(url.trim());
        }
    }

    private void removeSelected() {
        int[] selected = repoList.getSelectedIndices();
        for (int i = selected.length - 1; i >= 0; i--) {
            listModel.remove(selected[i]);
        }
    }

    /**
     * Returns true if the user clicked OK.
     */
    public boolean isSaved() {
        return saved;
    }

    /**
     * Returns the current list of repositories.
     */
    public List<String> getRepositories() {
        List<String> repos = new ArrayList<>();
        for (int i = 0; i < listModel.size(); i++) {
            repos.add(listModel.get(i));
        }
        return repos;
    }
}
