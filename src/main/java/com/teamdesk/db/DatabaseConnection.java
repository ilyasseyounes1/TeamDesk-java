package com.teamdesk.db;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens JDBC connections. Settings are read from db.properties in the
 * working folder, or from the classpath, or the defaults below are used.
 */
public final class DatabaseConnection {

    private static Properties settings;

    private DatabaseConnection() {
    }

    public static synchronized Connection getConnection() throws SQLException {
        if (settings == null) {
            settings = loadSettings();
        }
        return DriverManager.getConnection(
                settings.getProperty("db.url"),
                settings.getProperty("db.user"),
                settings.getProperty("db.password", ""));
    }

    public static synchronized String getSetting(String key, String defaultValue) {
        if (settings == null) {
            settings = loadSettings();
        }
        return settings.getProperty(key, defaultValue);
    }

    private static Properties loadSettings() {
        Properties p = new Properties();
        p.setProperty("db.url", "jdbc:mysql://localhost:3306/teamdesk");
        p.setProperty("db.user", "root");
        p.setProperty("db.password", "");

        Path file = Path.of("db.properties");
        try (InputStream in = Files.exists(file)
                ? Files.newInputStream(file)
                : DatabaseConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                p.load(in);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read db.properties", e);
        }
        return p;
    }
}
