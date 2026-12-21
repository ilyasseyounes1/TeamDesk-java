package com.teamdesk.ui;

import com.teamdesk.model.Department;
import com.teamdesk.model.User;
import com.teamdesk.ui.board.BoardPanel;
import com.teamdesk.ui.board.TaskDetailsDialog;
import com.teamdesk.ui.chat.ChatPanel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.FlowLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/** The main window with two tabs: Board and Chat. */
public class MainFrame extends JFrame {

    private final User me;
    private final List<User> users;
    private final List<Department> departments;
    private final JTabbedPane tabs = new JTabbedPane();
    private final BoardPanel boardPanel;
    private final ChatPanel chatPanel;
    private volatile boolean chatTabSelected;

    public MainFrame(User me, List<User> users, List<Department> departments) {
        super("TeamDesk");
        this.me = me;
        this.users = users;
        this.departments = departments;

        boardPanel = new BoardPanel(this);
        chatPanel = new ChatPanel(this);

        tabs.addTab("Board", boardPanel);
        tabs.addTab("Chat", chatPanel);
        tabs.addChangeListener(e -> {
            chatTabSelected = tabs.getSelectedComponent() == chatPanel;
            if (tabs.getSelectedComponent() == boardPanel) {
                boardPanel.reload();
            } else if (tabs.getSelectedComponent() == chatPanel) {
                chatPanel.onChatTabSelected();
            }
        });

        JButton logout = new JButton("Logout");
        logout.addActionListener(e -> logout());
        JPanel userBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        userBar.setOpaque(false);
        userBar.add(Ui.muted(me.getFullName() + " (" + me.getDepartmentName() + ")"));
        userBar.add(logout);
        tabs.putClientProperty("JTabbedPane.trailingComponent", userBar);
        tabs.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        setContentPane(tabs);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                chatPanel.stop();
            }
        });
        setSize(1150, 720);
        setLocationRelativeTo(null);
    }

    public User getMe() {
        return me;
    }

    public List<User> getUsers() {
        return users;
    }

    public List<Department> getDepartments() {
        return departments;
    }

    public boolean isChatTabSelected() {
        return chatTabSelected;
    }

    /** Opens the task page. Used by the board and by task cards in the chat. */
    public void openTask(int taskId) {
        new TaskDetailsDialog(this, taskId).setVisible(true);
        boardPanel.reload();
    }

    /** Switches to the Chat tab and shows one message. */
    public void showChatMessage(int roomId, int messageId) {
        tabs.setSelectedComponent(chatPanel);
        chatPanel.openRoom(roomId, messageId);
    }

    private void logout() {
        chatPanel.stop();
        dispose();
        new LoginFrame().setVisible(true);
    }
}