package com.teamdesk.service;

import com.teamdesk.dao.AttachmentDao;
import com.teamdesk.dao.MessageDao;
import com.teamdesk.dao.RoomDao;
import com.teamdesk.db.DatabaseConnection;
import com.teamdesk.exception.ValidationException;
import com.teamdesk.model.Attachment;
import com.teamdesk.model.Message;
import com.teamdesk.model.MessageType;
import com.teamdesk.model.Room;
import com.teamdesk.model.RoomType;
import com.teamdesk.model.User;

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

public class ChatService {

    private final RoomDao roomDao = new RoomDao();
    private final MessageDao messageDao = new MessageDao();
    private final AttachmentDao attachmentDao = new AttachmentDao();

    public List<Room> findMyRooms(int userId) throws SQLException {
        return roomDao.findForUser(userId);
    }

    public List<Room> findRoomsToJoin(int userId) throws SQLException {
        return roomDao.findPublicNotJoined(userId);
    }

    public List<Message> findMessages(int roomId, int afterId) throws SQLException {
        return messageDao.findByRoom(roomId, afterId);
    }

    public int countMembers(int roomId) throws SQLException {
        return roomDao.countMembers(roomId);
    }

    public void markRead(int roomId, int userId, int messageId) throws SQLException {
        roomDao.markRead(roomId, userId, messageId);
    }

    public void joinRoom(int roomId, int userId) throws SQLException {
        roomDao.addMember(roomId, userId);
    }

    public void leaveRoom(Room room, int userId) throws ValidationException, SQLException {
        if (room.getType() != RoomType.PUBLIC) {
            throw new ValidationException("You can only leave public rooms.");
        }
        roomDao.removeMember(room.getId(), userId);
    }

    /** Creates a public room and joins it. Returns the new room id. */
    public int createPublicRoom(String name, int userId) throws ValidationException, SQLException {
        String clean = name == null ? "" : name.trim().toLowerCase(Locale.ROOT).replace(' ', '-');
        if (!clean.matches("[a-z0-9_-]{2,40}")) {
            throw new ValidationException("Room names use 2 to 40 letters, numbers, - or _.");
        }
        if (roomDao.publicRoomExists(clean)) {
            throw new ValidationException("A room with this name already exists.");
        }
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int roomId = roomDao.insert(c, clean, RoomType.PUBLIC, null, userId);
                roomDao.addMember(c, roomId, userId);
                c.commit();
                return roomId;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Returns the private chat between two users, creating it the first time. */
    public int openPrivateChat(User me, User other) throws ValidationException, SQLException {
        if (other == null || other.getId() == me.getId()) {
            throw new ValidationException("Choose a teammate.");
        }
        Integer existing = roomDao.findPrivateRoomId(me.getId(), other.getId());
        if (existing != null) {
            return existing;
        }
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int roomId = roomDao.insert(c, "private", RoomType.PRIVATE, null, me.getId());
                roomDao.addMember(c, roomId, me.getId());
                roomDao.addMember(c, roomId, other.getId());
                c.commit();
                return roomId;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public void sendText(int roomId, int senderId, String text) throws ValidationException, SQLException {
        String body = text == null ? "" : text.trim();
        if (body.isEmpty()) {
            throw new ValidationException("Type a message first.");
        }
        if (body.length() > 5000) {
            throw new ValidationException("The message is too long (5000 characters max).");
        }
        Message m = newMessage(roomId, senderId, MessageType.TEXT);
        m.setBody(body);
        messageDao.insert(m);
    }

    public void sendTask(int roomId, int senderId, int taskId) throws SQLException {
        Message m = newMessage(roomId, senderId, MessageType.TASK);
        m.setTaskId(taskId);
        messageDao.insert(m);
    }

    /** Saves the file and the message together, in one transaction. */
    public void sendFile(int roomId, int senderId, File file, boolean asImage)
            throws ValidationException, IOException, SQLException {
        Attachment a = FileReader.read(file, senderId);
        if (asImage && (a.getContentType() == null || !a.getContentType().startsWith("image/"))) {
            throw new ValidationException("Choose an image file (png, jpg, or gif).");
        }
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int attachmentId = attachmentDao.insert(c, a);
                Message m = newMessage(roomId, senderId, asImage ? MessageType.IMAGE : MessageType.FILE);
                m.setAttachmentId(attachmentId);
                messageDao.insert(c, m);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public byte[] loadAttachmentData(int attachmentId) throws SQLException, ValidationException {
        byte[] data = attachmentDao.loadData(attachmentId);
        if (data == null) {
            throw new ValidationException("This file was deleted.");
        }
        return data;
    }

    private Message newMessage(int roomId, int senderId, MessageType type) {
        Message m = new Message();
        m.setRoomId(roomId);
        m.setSenderId(senderId);
        m.setType(type);
        return m;
    }
}
