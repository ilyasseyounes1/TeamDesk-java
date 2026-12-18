package com.teamdesk.dao;

import com.teamdesk.db.DatabaseConnection;
import com.teamdesk.model.Priority;
import com.teamdesk.model.Task;
import com.teamdesk.model.TaskStatus;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class TaskDao {

    private static final String SELECT =
            "SELECT t.*, a.full_name AS assignee_name, d.name AS department_name, c.full_name AS created_by_name "
                    + "FROM task t "
                    + "LEFT JOIN app_user a ON a.id = t.assignee_id "
                    + "JOIN department d ON d.id = t.department_id "
                    + "JOIN app_user c ON c.id = t.created_by ";

    public List<Task> findAll() throws SQLException {
        List<Task> result = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + "ORDER BY t.due_date IS NULL, t.due_date, t.id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(map(rs));
            }
        }
        return result;
    }

    /** Returns the task, or null if it was deleted. */
    public Task findById(int id) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(SELECT + "WHERE t.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public int insert(Task task) throws SQLException {
        String sql = "INSERT INTO task (title, description, status, priority, due_date, assignee_id, department_id, created_by) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fillCommon(ps, task);
            ps.setInt(8, task.getCreatedBy());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    public void update(Task task) throws SQLException {
        String sql = "UPDATE task SET title = ?, description = ?, status = ?, priority = ?, due_date = ?, "
                + "assignee_id = ?, department_id = ? WHERE id = ?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            fillCommon(ps, task);
            ps.setInt(8, task.getId());
            ps.executeUpdate();
        }
    }

    public void updateStatus(int taskId, TaskStatus status) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE task SET status = ? WHERE id = ?")) {
            ps.setString(1, status.name());
            ps.setInt(2, taskId);
            ps.executeUpdate();
        }
    }

    public void delete(int taskId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM task WHERE id = ?")) {
            ps.setInt(1, taskId);
            ps.executeUpdate();
        }
    }

    private void fillCommon(PreparedStatement ps, Task task) throws SQLException {
        ps.setString(1, task.getTitle());
        ps.setString(2, task.getDescription());
        ps.setString(3, task.getStatus().name());
        ps.setString(4, task.getPriority().name());
        if (task.getDueDate() == null) {
            ps.setNull(5, Types.DATE);
        } else {
            ps.setDate(5, Date.valueOf(task.getDueDate()));
        }
        if (task.getAssigneeId() == null) {
            ps.setNull(6, Types.INTEGER);
        } else {
            ps.setInt(6, task.getAssigneeId());
        }
        ps.setInt(7, task.getDepartmentId());
    }

    private Task map(ResultSet rs) throws SQLException {
        Task t = new Task();
        t.setId(rs.getInt("id"));
        t.setTitle(rs.getString("title"));
        t.setDescription(rs.getString("description"));
        t.setStatus(TaskStatus.valueOf(rs.getString("status")));
        t.setPriority(Priority.valueOf(rs.getString("priority")));
        Date due = rs.getDate("due_date");
        t.setDueDate(due == null ? null : due.toLocalDate());
        int assignee = rs.getInt("assignee_id");
        t.setAssigneeId(rs.wasNull() ? null : assignee);
        t.setAssigneeName(rs.getString("assignee_name"));
        t.setDepartmentId(rs.getInt("department_id"));
        t.setDepartmentName(rs.getString("department_name"));
        t.setCreatedBy(rs.getInt("created_by"));
        t.setCreatedByName(rs.getString("created_by_name"));
        t.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        return t;
    }
}
