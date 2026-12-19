package com.teamdesk.ui.chat;

import com.teamdesk.model.Room;
import com.teamdesk.service.ChatService;
import com.teamdesk.ui.Async;
import com.teamdesk.ui.MainFrame;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

/** Lists the public rooms the user has not joined. */
public class BrowseRoomsDialog extends JDialog {

    private final DefaultListModel<Room> model = new DefaultListModel<>();
    private final JList<Room> list = new JList<>(model);
    private final JLabel status = new JLabel("Loading...");

    public BrowseRoomsDialog(MainFrame main, ChatPanel chat) {
        super(main, "Browse rooms", true);
        int userId = main.getMe().getId();
        ChatService service = new ChatService();

        JButton close = new JButton("Close");
        close.addActionListener(e -> dispose());
        JButton join = new JButton("Join");
        join.setEnabled(false);
        list.addListSelectionListener(e -> join.setEnabled(list.getSelectedValue() != null));
        join.addActionListener(e -> {
            Room room = list.getSelectedValue();
            Async.run(this, () -> {
                service.joinRoom(room.getId(), userId);
                return null;
            }, ignored -> {
                dispose();
                chat.openRoom(room.getId(), null);
            });
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(close);
        buttons.add(join);

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 6, 10));
        content.add(status, BorderLayout.NORTH);
        content.add(new JScrollPane(list), BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        setSize(new Dimension(320, 360));
        setLocationRelativeTo(main);

        Async.run(this, () -> service.findRoomsToJoin(userId), rooms -> {
            rooms.forEach(model::addElement);
            status.setText(rooms.isEmpty() ? "You are in every room. Create a new one!" : "Pick a room to join.");
        });
    }
}

