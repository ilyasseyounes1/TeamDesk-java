package com.teamdesk.ui.chat;

import com.teamdesk.model.Message;
import com.teamdesk.model.Room;
import com.teamdesk.model.RoomType;
import com.teamdesk.model.Task;
import com.teamdesk.model.User;
import com.teamdesk.service.ChatService;
import com.teamdesk.service.TaskService;
import com.teamdesk.socket.ChatSocketHub;
import com.teamdesk.ui.Async;
import com.teamdesk.ui.MainFrame;
import com.teamdesk.ui.Ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.IntConsumer;

/** The Chat tab: rooms on the left, messages in the middle, input at the bottom. */
public class ChatPanel extends JPanel {

    private final MainFrame main;
    private final User me;
    private final ChatService service = new ChatService();
    private final RoomSidebar sidebar;
    private final MessageListPanel messageList;
    private final MessageInputBar inputBar;
    private final JLabel roomTitle = Ui.bold("Choose a room");
    private final JLabel memberCount = Ui.muted("");
    private final JButton leaveButton = new JButton("Leave room");
    private final ScheduledExecutorService timer;
    private final ChatRefreshTask refreshTask;
    private final IntConsumer socketListener;

    private List<Room> rooms = List.of();
    // Read by the refresh thread, so they are volatile.
    private volatile Room currentRoom;
    private volatile int lastMessageId;

    public ChatPanel(MainFrame main) {
        super(new BorderLayout());
        this.main = main;
        this.me = main.getMe();

        socketListener = roomId -> SwingUtilities.invokeLater(() -> onSocketUpdate(roomId));
        ChatSocketHub.INSTANCE.start();
        ChatSocketHub.INSTANCE.addListener(socketListener);

        sidebar = new RoomSidebar(this);
        messageList = new MessageListPanel(main, service);
        inputBar = new MessageInputBar(this);
        inputBar.setEnabled(false);

        leaveButton.setVisible(false);
        leaveButton.addActionListener(e -> leaveRoom());
        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerRight.setOpaque(false);
        headerRight.add(memberCount);
        headerRight.add(leaveButton);

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(java.awt.Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Ui.BORDER),
                BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        header.add(roomTitle, BorderLayout.WEST);
        header.add(headerRight, BorderLayout.EAST);

        JPanel center = new JPanel(new BorderLayout());
        center.add(header, BorderLayout.NORTH);
        center.add(messageList, BorderLayout.CENTER);
        inputBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Ui.BORDER), inputBar.getBorder()));
        center.add(inputBar, BorderLayout.SOUTH);

        add(sidebar, BorderLayout.WEST);
        add(center, BorderLayout.CENTER);

        refreshTask = new ChatRefreshTask(this, me.getId());
        timer = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "chat-refresh");
            t.setDaemon(true);
            return t;
        });

        // Open the department room first, with socket updates in real time.
        // The short timer remains as a fallback if a socket connection is unavailable.
        Async.run(this, () -> service.findMyRooms(me.getId()), list -> {
            rooms = list;
            sidebar.setRooms(list, 0);
            list.stream().filter(r -> r.getType() == RoomType.DEPARTMENT).findFirst()
                    .ifPresent(r -> openRoom(r.getId(), null));
            timer.scheduleWithFixedDelay(refreshTask, 2, 2, TimeUnit.SECONDS);
        });
    }

    public Room getCurrentRoom() {
        return currentRoom;
    }

    public int getLastMessageId() {
        return lastMessageId;
    }

    boolean shouldMarkMessagesRead() {
        return main.isChatTabSelected();
    }

    public void onChatTabSelected() {
        Room room = currentRoom;
        int messageId = lastMessageId;
        if (room != null && messageId > 0) {
            Async.run(this, () -> {
                service.markRead(room.getId(), me.getId(), messageId);
                return null;
            }, ignored -> refreshNow());
            return;
        }
        refreshNow();
    }

    /** Stops the refresh timer. Called on logout and when the window closes. */
    public void stop() {
        ChatSocketHub.INSTANCE.removeListener(socketListener);
        ChatSocketHub.INSTANCE.stop();
        timer.shutdownNow();
    }

    /** Opens a room and loads all its messages. highlightId may be null. */
    public void openRoom(int roomId, Integer highlightId) {
        boolean markRead = main.isChatTabSelected();
        Async.run(this, () -> {
            List<Message> messages = service.findMessages(roomId, 0);
            if (markRead && !messages.isEmpty()) {
                service.markRead(roomId, me.getId(), messages.get(messages.size() - 1).getId());
            }
            return new RoomData(service.findMyRooms(me.getId()), messages, service.countMembers(roomId));
        }, data -> {
            rooms = data.rooms;
            Room room = rooms.stream().filter(r -> r.getId() == roomId).findFirst().orElse(null);
            if (room == null) {
                JOptionPane.showMessageDialog(this, "You are not a member of this room.");
                return;
            }
            currentRoom = room;
            lastMessageId = data.messages.isEmpty() ? 0 : data.messages.get(data.messages.size() - 1).getId();

            roomTitle.setText(room.getDisplayName());
            memberCount.setText(data.memberCount + " members");
            leaveButton.setVisible(room.getType() == RoomType.PUBLIC);
            inputBar.setEnabled(true);
            inputBar.focusText();

            messageList.clear();
            messageList.append(data.messages);
            if (highlightId != null) {
                messageList.highlight(highlightId);
            }
            sidebar.setRooms(rooms, room.getId());
        });
    }

    /** Called on the Swing thread by ChatRefreshTask. */
    void applyRefresh(List<Room> newRooms, int roomId, List<Message> newMessages) {
        rooms = newRooms;
        Room room = currentRoom;
        if (room != null && room.getId() == roomId && !newMessages.isEmpty()) {
            messageList.append(newMessages);
            lastMessageId = Math.max(lastMessageId, newMessages.get(newMessages.size() - 1).getId());
        }
        sidebar.setRooms(newRooms, room == null ? 0 : room.getId());
    }

    void sendText(String text, Runnable onSent) {
        Room room = currentRoom;
        Async.run(this, () -> {
            service.sendText(room.getId(), me.getId(), text);
            return null;
        }, ignored -> {
            onSent.run();
            ChatSocketHub.INSTANCE.publish(room.getId());
            refreshNow();
        });
    }

    void sendFile(File file, boolean asImage) {
        Room room = currentRoom;
        Async.run(this, () -> {
            service.sendFile(room.getId(), me.getId(), file, asImage);
            return null;
        }, ignored -> {
            ChatSocketHub.INSTANCE.publish(room.getId());
            refreshNow();
        });
    }

    void shareTask() {
        Room room = currentRoom;
        Async.run(this, () -> new TaskService().findAll(), tasks -> {
            if (tasks.isEmpty()) {
                JOptionPane.showMessageDialog(this, "There are no tasks to share yet.");
                return;
            }
            JComboBox<Task> box = new JComboBox<>(tasks.toArray(new Task[0]));
            int answer = JOptionPane.showConfirmDialog(this, box, "Share a task",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            Task task = (Task) box.getSelectedItem();
            if (answer != JOptionPane.OK_OPTION || task == null) {
                return;
            }
            Async.run(this, () -> {
                service.sendTask(room.getId(), me.getId(), task.getId());
                return null;
            }, ignored -> {
                ChatSocketHub.INSTANCE.publish(room.getId());
                refreshNow();
            });
        });
    }

    void browseRooms() {
        new BrowseRoomsDialog(main, this).setVisible(true);
    }

    void createRoom() {
        String name = JOptionPane.showInputDialog(this, "Room name (for example: java-help)",
                "Create room", JOptionPane.PLAIN_MESSAGE);
        if (name == null) {
            return;
        }
        Async.run(this, () -> service.createPublicRoom(name, me.getId()), id -> openRoom(id, null));
    }

    void newPrivateChat() {
        JComboBox<User> box = new JComboBox<>();
        main.getUsers().stream().filter(u -> u.getId() != me.getId()).forEach(box::addItem);
        int answer = JOptionPane.showConfirmDialog(this, box, "New chat with...",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        User other = (User) box.getSelectedItem();
        if (answer != JOptionPane.OK_OPTION || other == null) {
            return;
        }
        Async.run(this, () -> service.openPrivateChat(me, other), id -> {
            ChatSocketHub.INSTANCE.publishRoomListChanged();
            openRoom(id, null);
        });
    }

    private void leaveRoom() {
        Room room = currentRoom;
        int answer = JOptionPane.showConfirmDialog(this, "Leave " + room.getDisplayName() + "?",
                "Leave room", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        Async.run(this, () -> {
            service.leaveRoom(room, me.getId());
            return null;
        }, ignored -> {
            currentRoom = null;
            lastMessageId = 0;
            messageList.clear();
            roomTitle.setText("Choose a room");
            memberCount.setText("");
            leaveButton.setVisible(false);
            inputBar.setEnabled(false);
            refreshNow();
        });
    }

    /** Runs a refresh right away instead of waiting for the timer. */
    private void refreshNow() {
        if (!timer.isShutdown()) {
            timer.execute(refreshTask);
        }
    }

    private void onSocketUpdate(int roomId) {
        Room room = currentRoom;
        if (room != null && room.getId() == roomId) {
            refreshNow();
        } else {
            refreshNow();
        }
    }

    /** What openRoom loads in the background. */
    private static final class RoomData {
        final List<Room> rooms;
        final List<Message> messages;
        final int memberCount;

        RoomData(List<Room> rooms, List<Message> messages, int memberCount) {
            this.rooms = rooms;
            this.memberCount = memberCount;
            this.messages = messages;
        }
    }
}
