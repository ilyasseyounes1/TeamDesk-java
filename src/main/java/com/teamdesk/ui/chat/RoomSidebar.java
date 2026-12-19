package com.teamdesk.ui.chat;

import com.teamdesk.model.Room;
import com.teamdesk.model.RoomType;
import com.teamdesk.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The list of rooms on the left of the chat. */
public class RoomSidebar extends JPanel {

    private static final Color SELECTED = new Color(47, 111, 190);

    private final ChatPanel chat;
    private final JPanel list = new JPanel();
    private String lastSignature = "";

    public RoomSidebar(ChatPanel chat) {
        super(new BorderLayout());
        this.chat = chat;
        setBackground(Ui.PANEL_BG);
        setPreferredSize(new Dimension(230, 100));
        setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, Ui.BORDER));

        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);
        list.setBorder(BorderFactory.createEmptyBorder(6, 8, 8, 8));
        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        add(scroll, BorderLayout.CENTER);
    }

    /** Rebuilds the list, but only when something changed, so it does not flicker. */
    public void setRooms(List<Room> rooms, int selectedRoomId) {
        String signature = selectedRoomId + "|" + rooms.stream()
                .map(r -> r.getId() + ":" + r.getDisplayName() + ":" + r.getUnreadCount())
                .collect(Collectors.joining(","));
        if (signature.equals(lastSignature)) {
            return;
        }
        lastSignature = signature;

        Map<RoomType, List<Room>> byType = rooms.stream().collect(Collectors.groupingBy(Room::getType));
        list.removeAll();

        addSection("DEPARTMENT", byType.get(RoomType.DEPARTMENT), selectedRoomId);

        addSection("ROOMS", byType.get(RoomType.PUBLIC), selectedRoomId);
        addButton("Browse rooms", chat::browseRooms);
        addButton("Create room", chat::createRoom);

        addSection("PRIVATE", byType.get(RoomType.PRIVATE), selectedRoomId);
        addButton("New chat", chat::newPrivateChat);

        list.revalidate();
        list.repaint();
    }

    private void addSection(String title, List<Room> rooms, int selectedRoomId) {
        JLabel label = Ui.muted(title);
        label.setBorder(BorderFactory.createEmptyBorder(10, 2, 4, 0));
        list.add(left(label));
        if (rooms == null) {
            return;
        }
        for (Room room : rooms) {
            list.add(left(roomRow(room, room.getId() == selectedRoomId)));
        }
    }

    private JComponent roomRow(Room room, boolean selected) {
        JPanel row = new JPanel(new BorderLayout());
        row.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        row.setOpaque(selected);
        row.setBackground(SELECTED);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel name = new JLabel(room.getDisplayName());
        if (selected) {
            name.setForeground(Color.WHITE);
        }
        row.add(name, BorderLayout.CENTER);

        if (room.getUnreadCount() > 0 && !selected) {
            JLabel badge = new JLabel(" " + room.getUnreadCount() + " ");
            badge.setOpaque(true);
            badge.setBackground(new Color(217, 83, 79));
            badge.setForeground(Color.WHITE);
            row.add(badge, BorderLayout.EAST);
        }

        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                chat.openRoom(room.getId(), null);
            }
        });
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
        return row;
    }

    private void addButton(String text, Runnable action) {
        JButton button = new JButton(text);
        button.addActionListener(e -> action.run());
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
        list.add(Box.createVerticalStrut(4));
        list.add(left(button));
    }

    private static <T extends JComponent> T left(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }
}