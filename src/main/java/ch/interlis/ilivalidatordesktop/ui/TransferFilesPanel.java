package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Panel for selecting transfer files via drag & drop or file chooser.
 * Shows a friendly drop zone and toggles between file list and empty state.
 */
public class TransferFilesPanel extends JPanel {

    private final DefaultListModel<String> fileListModel = new DefaultListModel<>();
    private JList<String> fileList;
    private Consumer<List<String>> onFilesChanged;

    // Empty state components
    private JPanel listPanel;
    private JLabel emptyLabel;

    public TransferFilesPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx, wrap", "[grow][]", "[][][grow]"));
        initialize();
    }

    private void initialize() {
        JLabel title = new JLabel(UiText.get("transfer.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0, span 2");

        // --- Drop zone ---
        JPanel dropZone = new JPanel(new MigLayout("fill, insets 0", "[center]", "[][]"));
        dropZone.setBorder(BorderFactory.createDashedBorder(
            UIManager.getColor("Component.borderColor"), 2f, 8f, 4f, true));
        dropZone.setBackground(UIManager.getColor("Panel.background"));
        dropZone.setOpaque(true);

        JLabel dropIcon = new JLabel(UiText.get("transfer.dropIcon"));
        dropIcon.setFont(dropIcon.getFont().deriveFont(Font.PLAIN, 24f));
        dropIcon.setForeground(UIManager.getColor("Label.disabledForeground"));
        dropIcon.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel dropLabel = new JLabel(UiText.get("transfer.drop"));
        dropLabel.setHorizontalAlignment(SwingConstants.CENTER);
        dropLabel.setForeground(UIManager.getColor("Label.disabledForeground"));

        JButton chooseButton = new JButton(UiText.get("transfer.choose"));
        chooseButton.addActionListener(e -> chooseFiles());

        dropZone.add(dropIcon, "cell 0 0, wrap");
        dropZone.add(dropLabel, "cell 0 0, wrap");
        dropZone.add(chooseButton, "cell 0 1");

        new DropTarget(dropZone, new DropTargetAdapter() {
            @Override
            public void drop(DropTargetDropEvent dtde) {
                handleDrop(dtde);
            }
        });

        add(dropZone, "cell 0 1, growx, h 96!, span 2");

        // --- File list with empty state toggle ---
        fileList = new JList<>(fileListModel);
        fileList.setVisibleRowCount(3);
        fileList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        JScrollPane listScroll = new JScrollPane(fileList);
        listScroll.setPreferredSize(new Dimension(300, 72));

        listPanel = new JPanel(new MigLayout("insets 0, fill", "[grow]", "[grow]"));
        listPanel.add(listScroll, "cell 0 0, grow");
        add(listPanel, "cell 0 2, growx");

        emptyLabel = new JLabel("<html><i>" + UiText.get("transfer.empty") + "</i></html>");
        emptyLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
        emptyLabel.setHorizontalAlignment(SwingConstants.LEFT);
        add(emptyLabel, "cell 0 2, growx");

        JButton removeButton = new JButton(UiText.get("transfer.remove"));
        removeButton.addActionListener(e -> removeSelectedFiles());
        add(removeButton, "cell 1 2, aligny top");

        updateEmptyState();
    }

    private void updateEmptyState() {
        boolean empty = fileListModel.isEmpty();
        listPanel.setVisible(!empty);
        emptyLabel.setVisible(empty);
        revalidate();
        repaint();
    }

    private void handleDrop(DropTargetDropEvent dtde) {
        try {
            dtde.acceptDrop(DnDConstants.ACTION_COPY);
            @SuppressWarnings("unchecked")
            List<File> files = (List<File>) dtde.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);
            List<String> paths = new ArrayList<>();
            for (File f : files) {
                paths.add(f.getAbsolutePath());
            }
            addFiles(paths);
            dtde.dropComplete(true);
        } catch (Exception ex) {
            dtde.dropComplete(false);
        }
    }

    private void chooseFiles() {
        JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "INTERLIS Transferdateien (*.xtf, *.itf, *.xml)", "xtf", "itf", "xml"
        ));
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            List<String> paths = new ArrayList<>();
            for (File f : chooser.getSelectedFiles()) {
                paths.add(f.getAbsolutePath());
            }
            addFiles(paths);
        }
    }

    public void addFiles(List<String> paths) {
        for (String p : paths) {
            if (!fileListModel.contains(p)) {
                fileListModel.addElement(p);
            }
        }
        updateEmptyState();
        fireFilesChanged();
    }

    private void removeSelectedFiles() {
        int[] selected = fileList.getSelectedIndices();
        for (int i = selected.length - 1; i >= 0; i--) {
            fileListModel.remove(selected[i]);
        }
        updateEmptyState();
        fireFilesChanged();
    }

    public List<String> getFiles() {
        List<String> files = new ArrayList<>();
        for (int i = 0; i < fileListModel.size(); i++) {
            files.add(fileListModel.get(i));
        }
        return files;
    }

    public void setOnFilesChanged(Consumer<List<String>> callback) {
        this.onFilesChanged = callback;
    }

    private void fireFilesChanged() {
        if (onFilesChanged != null) {
            onFilesChanged.accept(getFiles());
        }
    }
}
