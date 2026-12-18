package com.teamdesk.dao;

import com.teamdesk.db.DatabaseConnection;
import com.teamdesk.model.Attachment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class AttachmentDao {

    /** Inserts a file inside an open transaction and returns the new id. */
    public int insert(Connection c, Attachment a) throws SQLException {
        String sql = "INSERT INTO attachment (file_name, content_type, size_bytes, data, uploaded_by, task_id) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, a.getFileName());
            ps.setString(2, a.getContentType());
            ps.setInt(3, a.getSizeBytes());
            ps.setBytes(4, a.getData());
            ps.setInt(5, a.getUploadedBy());
            if (a.getTaskId() == null) {
                ps.setNull(6, Types.INTEGER);
            } else {
                ps.setInt(6, a.getTaskId());
            }
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /** Lists a task's files without loading their data. */
    public List<Attachment> findByTask(int taskId) throws SQLException {
        String sql = "SELECT id, file_name, content_type, size_bytes FROM attachment WHERE task_id = ? ORDER BY id";
        List<Attachment> result = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, taskId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Attachment(rs.getInt("id"), rs.getString("file_name"),
                            rs.getString("content_type"), rs.getInt("size_bytes")));
                }
            }
        }
        return result;
    }

    public byte[] loadData(int attachmentId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT data FROM attachment WHERE id = ?")) {
            ps.setInt(1, attachmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBytes("data") : null;
            }
        }
    }

    public void delete(int attachmentId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM attachment WHERE id = ?")) {
            ps.setInt(1, attachmentId);
            ps.executeUpdate();
        }
    }
}
