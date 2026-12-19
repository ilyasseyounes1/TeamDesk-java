package com.teamdesk.ui.chat;

import com.teamdesk.model.Message;
import com.teamdesk.model.Room;
import com.teamdesk.service.ChatService;

import javax.swing.SwingUtilities;
import java.util.List;

/**
 * Runs every 2 seconds on a background thread. Loads new messages for the
 * open room and the unread counts, then updates the screen on the Swing thread.
 */
public class ChatRefreshTask implements Runnable {

    private final ChatPanel chat;
    private final int userId;
    private final ChatService service = new ChatService();

    public ChatRefreshTask(ChatPanel chat, int userId) {
        this.chat = chat;
        this.userId = userId;
    }

    @Override
    public void run() {
        try {
            Room room = chat.getCurrentRoom();
            int roomId = room == null ? 0 : room.getId();
            List<Message> newMessages = roomId == 0
                    ? List.of()
                    : service.findMessages(roomId, chat.getLastMessageId());
            if (!newMessages.isEmpty()) {
                service.markRead(roomId, userId, newMessages.get(newMessages.size() - 1).getId());
            }
            List<Room> rooms = service.findMyRooms(userId);
            SwingUtilities.invokeLater(() -> chat.applyRefresh(rooms, roomId, newMessages));
        } catch (Exception e) {
            // Keep the timer running: the next refresh will try again.
            System.err.println("Chat refresh failed: " + e.getMessage());
        }
    }
}
