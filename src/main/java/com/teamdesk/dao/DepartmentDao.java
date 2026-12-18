package com.teamdesk.dao;

import com.teamdesk.db.DatabaseConnection;
import com.teamdesk.model.Department;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DepartmentDao {

    public List<Department> findAll() throws SQLException {
        String sql = "SELECT id, name FROM department ORDER BY name";
        List<Department> result = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new Department(rs.getInt("id"), rs.getString("name")));
            }
        }
        return result;
    }
}

