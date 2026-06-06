package ch.interlis.ilivalidatordesktop.ui;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Panel for selecting transfer files via drag & drop or file chooser.
 *
 * <p>The file list and the remove button are laid out as a single row:
 * the list/empty-state fills all available width and the remove button keeps
 * its preferred width on the right. This prevents the file list from becoming
 * too narrow while keeping it visually aligned with the remove button.</p>
 */
public class TransferFilesPanel extends JPanel {

    private static final String CARD_FILES = "files";
    private static final String CARD_EMPTY = "empty";

    private static final java.util.Set<String> ALLOWED_EXTENSIONS = java.util.Set.of("itf", "xml", "xtf");

    private final DefaultListModel<SelectedFile> fileListModel = new DefaultListModel<>();
    private JList<SelectedFile> fileList;
    private Consumer<List<String>> onFilesChanged;

    private JScrollPane listScroll;
    private JLabel emptyLabel;
    private JButton removeButton;
    private JPanel fileContentPanel;
    private CardLayout fileContentLayout;

    public TransferFilesPanel() {
        super(new MigLayout("insets 8 8 8 8, fillx, wrap", "[grow,fill]", "[][][]"));
        initialize();
    }

    private void initialize() {
        JLabel title = new JLabel(UiText.get("transfer.title"));
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        add(title, "cell 0 0, growx");

        // --- Drop zone ---
        JPanel dropZone = new JPanel(new MigLayout("fill, insets 0", "[center]", "[][]"));
        dropZone.setBorder(BorderFactory.createDashedBorder(
            UIManager.getColor("Component.borderColor"), 2f, 8f, 4f, true));
        dropZone.setBackground(UIManager.getColor("Panel.background"));
        dropZone.setOpaque(true);

        JLabel dropLabel = new JLabel(UiText.get("transfer.drop"));
        dropLabel.setHorizontalAlignment(SwingConstants.CENTER);
        dropLabel.setForeground(UIManager.getColor("Label.disabledForeground"));

        JButton chooseButton = new JButton(UiText.get("transfer.choose"));
        chooseButton.addActionListener(e -> chooseFiles());

        dropZone.add(dropLabel, "cell 0 0, wrap");
        dropZone.add(chooseButton, "cell 0 1");

        final Border originalDropBorder = dropZone.getBorder();
        final Color accentColor = UIManager.getColor("Component.focusColor");
        Border highlightBorder = BorderFactory.createDashedBorder(
            accentColor != null ? accentColor : Color.BLUE, 2f, 8f, 4f, true);

        new DropTarget(dropZone, new DropTargetAdapter() {
            @Override
            public void dragEnter(DropTargetDragEvent dtde) {
                if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    dtde.acceptDrag(DnDConstants.ACTION_COPY);
                    dropZone.setBorder(highlightBorder);
                } else {
                    dtde.rejectDrag();
                }
            }

            @Override
            public void dragExit(DropTargetEvent dte) {
                dropZone.setBorder(originalDropBorder);
            }

            @Override
            public void drop(DropTargetDropEvent dtde) {
                dropZone.setBorder(originalDropBorder);
                handleDrop(dtde);
            }
        });

        add(dropZone, "cell 0 1, growx, pushx, h 96!");

        // --- File list / empty-state row ---
        fileList = new JList<>(fileListModel);
        fileList.setVisibleRowCount(3);
        fileList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        fileList.setCellRenderer(new FileListRenderer());

        listScroll = new JScrollPane(fileList,
            ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
            ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        listScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        listScroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);

        emptyLabel = new JLabel("<html><i>" + UiText.get("transfer.empty") + "</i></html>");
        emptyLabel.setForeground(UIManager.getColor("Label.disabledForeground"));
        emptyLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel emptyPanel = new JPanel(new BorderLayout());
        emptyPanel.setOpaque(false);
        emptyPanel.add(emptyLabel, BorderLayout.CENTER);

        fileContentLayout = new CardLayout();
        fileContentPanel = new JPanel(fileContentLayout);
        fileContentPanel.add(listScroll, CARD_FILES);
        fileContentPanel.add(emptyPanel, CARD_EMPTY);

        removeButton = new JButton(UiText.get("transfer.remove"));
        removeButton.addActionListener(e -> removeSelectedFiles());

        JPanel fileRow = new JPanel(new MigLayout(
            "insets 0, fillx",
            "[grow,fill][pref!]",
            "[grow]"
        ));
        fileRow.setOpaque(false);
        fileRow.add(fileContentPanel, "cell 0 0, growx, pushx, wmin 0, h 92!");
        fileRow.add(removeButton, "cell 1 0, aligny top");

        add(fileRow, "cell 0 2, growx, pushx");

        updateEmptyState();
    }

    private void updateEmptyState() {
        boolean empty = fileListModel.isEmpty();

        if (fileContentLayout != null && fileContentPanel != null) {
            fileContentLayout.show(fileContentPanel, empty ? CARD_EMPTY : CARD_FILES);
        }

        if (removeButton != null) {
            removeButton.setEnabled(!empty);
        }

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
                if (isAllowedFile(f)) {
                    paths.add(f.getAbsolutePath());
                }
            }
            if (!paths.isEmpty()) {
                addFiles(paths);
                dtde.dropComplete(true);
            } else {
                dtde.dropComplete(false);
            }
        } catch (Exception ex) {
            dtde.dropComplete(false);
        }
    }

    private static boolean isAllowedFile(File f) {
        if (f == null || f.isDirectory()) {
            return false;
        }
        String name = f.getName();
        int idx = name.lastIndexOf('.');
        if (idx < 0 || idx == name.length() - 1) {
            return false;
        }
        String ext = name.substring(idx + 1).toLowerCase();
        return ALLOWED_EXTENSIONS.contains(ext);
    }

    private void chooseFiles() {
        JFileChooser chooser = new JFileChooser();
        chooser.setMultiSelectionEnabled(true);
        chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
            "INTERLIS Transferdateien (*.xtf, *.itf, *.xml)", "xtf", "itf", "xml"
        ));
        chooser.setAcceptAllFileFilterUsed(false);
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
            if (!containsPath(p)) {
                fileListModel.addElement(new SelectedFile(p));
            }
        }
        updateEmptyState();
        fireFilesChanged();
    }

    private boolean containsPath(String p) {
        for (int i = 0; i < fileListModel.size(); i++) {
            if (fileListModel.get(i).path().equals(p)) {
                return true;
            }
        }
        return false;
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
            files.add(fileListModel.get(i).path());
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

    // ---- Inner classes ----

    private static class SelectedFile {
        private final String path;

        SelectedFile(String path) {
            this.path = path;
        }

        String path() {
            return path;
        }

        String fileName() {
            return new File(path).getName();
        }

        String shortenedPath() {
            File f = new File(path);
            String parent = f.getParent();
            if (parent == null) return path;
            if (path.length() <= 80) return path;

            // Heuristic: "…/lastSegment/filename".
            int idx = parent.lastIndexOf(File.separator);
            String shortParent = parent;
            if (idx > 0) {
                shortParent = "\u2026" + File.separator + parent.substring(idx + 1);
            }
            return shortParent + File.separator + fileName();
        }
    }

    private static class FileListRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(
                list, value, index, isSelected, cellHasFocus);
            if (value instanceof SelectedFile sf) {
                String fileName = sf.fileName();
                label.setText(fileName);
                label.setToolTipText(sf.path());
            }
            return label;
        }
    }
}
