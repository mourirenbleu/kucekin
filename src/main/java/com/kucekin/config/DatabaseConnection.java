package com.kucekin.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/**
 * Creates MySQL connections from {@code config/db.properties}.
 * This class was referenced by every DAO but missing from the repository.
 */
public final class DatabaseConnection {
    private static final Path CONFIG_PATH = Path.of("config", "db.properties");
    private static volatile Properties cachedProperties;

    private DatabaseConnection() {}

    public static Connection getConnection() throws SQLException {
        Properties properties = properties();
        String url = "jdbc:mysql://" + host(properties) + ":" + port(properties) + "/" + databaseName(properties)
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Makassar";
        return DriverManager.getConnection(url, username(properties), password(properties));
    }

    /** Creates the configured database when a fresh MySQL installation has none yet. */
    public static void ensureDatabaseExists() throws SQLException {
        Properties properties = properties();
        String database = databaseName(properties);
        String url = "jdbc:mysql://" + host(properties) + ":" + port(properties)
                + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Makassar";
        try (Connection connection = DriverManager.getConnection(url, username(properties), password(properties));
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + database + "`");
        }
    }

    private static Properties properties() throws SQLException {
        Properties local = cachedProperties;
        if (local != null) return local;
        synchronized (DatabaseConnection.class) {
            if (cachedProperties == null) {
                Properties loaded = new Properties();
                if (Files.exists(CONFIG_PATH)) {
                    try (InputStream input = Files.newInputStream(CONFIG_PATH)) {
                        loaded.load(input);
                    } catch (IOException e) {
                        throw new SQLException("Gagal membaca config/db.properties.", e);
                    }
                }
                cachedProperties = loaded;
            }
            return cachedProperties;
        }
    }

    private static String host(Properties p) { return p.getProperty("db.host", "localhost").trim(); }
    private static String port(Properties p) { return p.getProperty("db.port", "3306").trim(); }
    private static String username(Properties p) { return p.getProperty("db.username", "root").trim(); }
    private static String password(Properties p) { return p.getProperty("db.password", ""); }

    private static String databaseName(Properties p) throws SQLException {
        String name = p.getProperty("db.name", "kucekin").trim();
        if (!name.matches("[A-Za-z0-9_]+")) {
            throw new SQLException("Nama database pada config/db.properties tidak valid.");
        }
        return name;
    }
}
