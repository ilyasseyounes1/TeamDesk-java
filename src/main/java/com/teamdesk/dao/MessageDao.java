package com.teamdesk.dao;

import com.teamdesk.db.DatabaseConnection;
import com.teamdesk.model.Message;
import com.teamdesk.model.MessageType;
import com.teamdesk.model.RoomType;
import com.teamdesk.model.TaskStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class MessageDao {

    private static final String SELECT =
            "SELECT m.id, m.room_id, m.sender_id, m.type, m.body, m.attachment_id, m.task_id, m.sent_at, "
                    + " r.name AS room_name, r.type AS room_type, u.full_name AS sender_name, "
                    + " a.file_name, a.size_bytes, t.title AS task_title, t.status AS task_status "
                    + "FROM message m "
                    + "JOIN room r ON r.id = m.room_id "
                    + "JOIN app_user u ON u.id = m.sender_id "
                    + "LEFT JOIN attachment a ON a.id = m.attachment_id "
                    + "LEFT JOIN task t ON t.id = m.task_id ";

    /** Inserts a message inside an open transaction. */
    public void insert(Connection c, Message m) throws SQLException {
        String sql = "INSERT INTO message (room_id, sender_id, type, body, attachment_id, task_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, m.getRoomId());
            ps.setInt(2, m.getSenderId());
            ps.setString(3, m.getType().name());
            ps.setString(4, m.getBody());
            setNullableInt(ps, 5, m.getAttachmentId());
            setNullableInt(ps, 6, m.getTaskId());
            ps.executeUpdate();
        }
    }

    public void insert(Message m) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            insert(c, m);
        }
    }

    /** Messages in a room with an id greater than afterId, oldest first. Use 0 to load all. */
    public List<Message> findByRoom(int roomId, int afterId) throws SQLException {
        String sql = SELECT + "WHERE m.room_id = ? AND m.id > ? ORDER BY m.id";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, afterId);
            return readAll(ps);
        }
    }

    /**
     * Messages that link a task, but only in rooms the user belongs to,
     * so nobody sees a private chat they are not part of.
     */
    public List<Message> findByTask(int taskId, int userId) throws SQLException {
        String sql = SELECT + "JOIN room_member rm ON rm.room_id = m.room_id AND rm.user_id = ? "
                + "WHERE m.task_id = ? ORDER BY m.id";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, taskId);
            return readAll(ps);
        }
    }

    private List<Message> readAll(PreparedStatement ps) throws SQLException {
        List<Message> result = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        }
        return result;
    }

    private Message map(ResultSet rs) throws SQLException {
        Message m = new Message();
        m.setId(rs.getInt("id"));
        m.setRoomId(rs.getInt("room_id"));
        m.setRoomName(rs.getString("room_name"));
        m.setRoomType(RoomType.valueOf(rs.getString("room_type")));
        m.setSenderId(rs.getInt("sender_id"));
        m.setSenderName(rs.getString("sender_name"));
        m.setType(MessageType.valueOf(rs.getString("type")));
        m.setBody(rs.getString("body"));
        int attachmentId = rs.getInt("attachment_id");
        m.setAttachmentId(rs.wasNull() ? null : attachmentId);
        m.setAttachmentName(rs.getString("file_name"));
        m.setAttachmentSize(rs.getInt("size_bytes"));
        int taskId = rs.getInt("task_id");
        m.setTaskId(rs.wasNull() ? null : taskId);
        m.setTaskTitle(rs.getString("task_title"));
        String status = rs.getString("task_status");
        m.setTaskStatus(status == null ? null : TaskStatus.valueOf(status));
        m.setSentAt(rs.getTimestamp("sent_at").toLocalDateTime());
        return m;
    }

    private void setNullableInt(PreparedStatement ps, int index, Integer value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.INTEGER);
        } else {
            ps.setInt(index, value);
        }
    }
}