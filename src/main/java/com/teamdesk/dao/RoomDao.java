package com.teamdesk.dao;

import com.teamdesk.db.DatabaseConnection;
import com.teamdesk.model.Room;
import com.teamdesk.model.RoomType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class RoomDao {

    /** The rooms a user belongs to, with unread counts. */
    public List<Room> findForUser(int userId) throws SQLException {
        String sql = "SELECT r.id, r.name, r.type, "
                + " (SELECT COUNT(*) FROM message m WHERE m.room_id = r.id "
                + "    AND m.id > rm.last_read_message_id AND m.sender_id <> ?) AS unread, "
                + " (SELECT u.full_name FROM room_member o JOIN app_user u ON u.id = o.user_id "
                + "    WHERE o.room_id = r.id AND o.user_id <> ? LIMIT 1) AS other_name "
                + "FROM room r JOIN room_member rm ON rm.room_id = r.id AND rm.user_id = ? "
                + "ORDER BY r.type, r.name";
        List<Room> result = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            ps.setInt(3, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RoomType type = RoomType.valueOf(rs.getString("type"));
                    String other = type == RoomType.PRIVATE ? rs.getString("other_name") : null;
                    result.add(new Room(rs.getInt("id"), rs.getString("name"), type, rs.getInt("unread"), other));
                }
            }
        }
        return result;
    }

    /** Public rooms the user has not joined yet. */
    public List<Room> findPublicNotJoined(int userId) throws SQLException {
        String sql = "SELECT r.id, r.name FROM room r WHERE r.type = 'PUBLIC' AND r.id NOT IN "
                + "(SELECT room_id FROM room_member WHERE user_id = ?) ORDER BY r.name";
        List<Room> result = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Room(rs.getInt("id"), rs.getString("name"), RoomType.PUBLIC, 0, null));
                }
            }
        }
        return result;
    }

    public boolean publicRoomExists(String name) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT 1 FROM room WHERE type = 'PUBLIC' AND name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Returns the department's room id, or null if it has none. */
    public Integer findDepartmentRoomId(Connection c, int departmentId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT id FROM room WHERE type = 'DEPARTMENT' AND department_id = ?")) {
            ps.setInt(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("id") : null;
            }
        }
    }

    /** Returns the private room shared by two users, or null. */
    public Integer findPrivateRoomId(int userA, int userB) throws SQLException {
        String sql = "SELECT r.id FROM room r "
                + "JOIN room_member a ON a.room_id = r.id AND a.user_id = ? "
                + "JOIN room_member b ON b.room_id = r.id AND b.user_id = ? "
                + "WHERE r.type = 'PRIVATE' LIMIT 1";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userA);
            ps.setInt(2, userB);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("id") : null;
            }
        }
    }

    /** Inserts a room inside an open transaction and returns the new id. */
    public int insert(Connection c, String name, RoomType type, Integer departmentId, int createdBy) throws SQLException {
        String sql = "INSERT INTO room (name, type, department_id, created_by) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, type.name());
            if (departmentId == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, departmentId);
            }
            ps.setInt(4, createdBy);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public void addMember(Connection c, int roomId, int userId) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT IGNORE INTO room_member (room_id, user_id) VALUES (?, ?)")) {
            ps.setInt(1, roomId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void addMember(int roomId, int userId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            addMember(c, roomId, userId);
        }
    }

    public void removeMember(int roomId, int userId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM room_member WHERE room_id = ? AND user_id = ?")) {
            ps.setInt(1, roomId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public int countMembers(int roomId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM room_member WHERE room_id = ?")) {
            ps.setInt(1, roomId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Remembers the last message the user has seen in a room. */
    public void markRead(int roomId, int userId, int messageId) throws SQLException {
        String sql = "UPDATE room_member SET last_read_message_id = GREATEST(last_read_message_id, ?) "
                + "WHERE room_id = ? AND user_id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, messageId);
            ps.setInt(2, roomId);
            ps.setInt(3, userId);
            ps.executeUpdate();
        }
    }
}
