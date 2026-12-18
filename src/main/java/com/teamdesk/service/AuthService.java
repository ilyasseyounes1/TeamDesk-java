package com.teamdesk.service;

import com.teamdesk.dao.RoomDao;
import com.teamdesk.dao.UserDao;
import com.teamdesk.db.DatabaseConnection;
import com.teamdesk.exception.ValidationException;
import com.teamdesk.model.Department;
import com.teamdesk.model.User;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HexFormat;

public class AuthService {

    private final UserDao userDao = new UserDao();
    private final RoomDao roomDao = new RoomDao();

    public User login(String username, String password) throws ValidationException, SQLException {
        String name = username == null ? "" : username.trim().toLowerCase();
        if (name.isEmpty() || password == null || password.isEmpty()) {
            throw new ValidationException("Enter your username and password.");
        }
        User user = userDao.findByLogin(name, hash(name, password));
        if (user == null) {
            throw new ValidationException("Wrong username or password.");
        }
        return user;
    }

    /** Creates an account and adds the user to their department's room, in one transaction. */
    public void register(String username, String fullName, Department department, String password, String confirm)
            throws ValidationException, SQLException {
        String name = username == null ? "" : username.trim().toLowerCase();
        String full = fullName == null ? "" : fullName.trim();

        if (!name.matches("[a-z0-9_]{3,30}")) {
            throw new ValidationException("Username must be 3 to 30 characters: letters, numbers, or _.");
        }
        if (full.isEmpty() || full.length() > 80) {
            throw new ValidationException("Enter your full name (80 characters max).");
        }
        if (department == null) {
            throw new ValidationException("Choose a department.");
        }
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must have at least 6 characters.");
        }
        if (!password.equals(confirm)) {
            throw new ValidationException("The two passwords are different.");
        }
        if (userDao.usernameExists(name)) {
            throw new ValidationException("This username is already taken.");
        }

        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int userId = userDao.insert(c, name, full, hash(name, password), department.getId());
                Integer roomId = roomDao.findDepartmentRoomId(c, department.getId());
                if (roomId != null) {
                    roomDao.addMember(c, roomId, userId);
                }
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** SHA-256 of "username:password". The seed file uses the same formula. */
    static String hash(String username, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((username + ":" + password).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
