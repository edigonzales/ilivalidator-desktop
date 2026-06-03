package ch.interlis.ilivalidatordesktop.ui.tools;

import ch.interlis.ilivalidatordesktop.util.UiText;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;

/**
 * Container panel for tool modes (CheckRepo, CreateIliData, UpdateIliData).
 */
public class ToolsPanel extends JPanel {

    private final CardLayout cardLayout;
    private final CheckRepositoryPanel checkRepoPanel;
    private final CreateIliDataPanel createIliDataPanel;
    private final UpdateIliDataPanel updateIliDataPanel;

    public ToolsPanel() {
        super(new BorderLayout());

        // Navigation on the left
        JPanel navPanel = new JPanel(new MigLayout("insets 8, wrap", "[fill]", "[][][]push"));
        navPanel.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, UIManager.getColor("Component.borderColor")));

        JButton checkRepoBtn = new JButton(UiText.get("tool.checkRepo"));
        checkRepoBtn.addActionListener(e -> showCard("checkRepo"));
        navPanel.add(checkRepoBtn, "cell 0 0");

        JButton createBtn = new JButton(UiText.get("tool.createIliData"));
        createBtn.addActionListener(e -> showCard("createIliData"));
        navPanel.add(createBtn, "cell 0 1");

        JButton updateBtn = new JButton(UiText.get("tool.updateIliData"));
        updateBtn.addActionListener(e -> showCard("updateIliData"));
        navPanel.add(updateBtn, "cell 0 2");

        add(navPanel, BorderLayout.WEST);

        // Card content
        cardLayout = new CardLayout();
        JPanel content = new JPanel(cardLayout);

        checkRepoPanel = new CheckRepositoryPanel();
        createIliDataPanel = new CreateIliDataPanel();
        updateIliDataPanel = new UpdateIliDataPanel();

        content.add(checkRepoPanel, "checkRepo");
        content.add(createIliDataPanel, "createIliData");
        content.add(updateIliDataPanel, "updateIliData");

        add(content, BorderLayout.CENTER);

        showCard("checkRepo");
    }

    private void showCard(String name) {
        cardLayout.show((Container) getComponent(1), name);
    }
}
