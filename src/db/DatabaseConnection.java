package db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

public final class DatabaseConnection {
    private static final Path CONFIG_PATH = Path.of("config", "db.properties");
    private static final String OPTIONS =
            "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Makassar";
    private static Properties cachedProperties;

    private DatabaseConnection() {}

    public static Connection getConnection() throws SQLException {
        Properties config = properties();
        return connect(config, databaseName(config));
    }

    public static void ensureDatabaseExists() throws SQLException {
        Properties config = properties();
        String database = databaseName(config);

        try (Connection connection = connect(config, "");
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + database + "`");
        }
    }

    private static Connection connect(Properties config, String database) throws SQLException {
        String host = config.getProperty("db.host", "localhost").trim();
        String port = config.getProperty("db.port", "3306").trim();
        String username = config.getProperty("db.username", "root").trim();
        String password = config.getProperty("db.password", "");
        String url = "jdbc:mysql://" + host + ":" + port + "/" + database + OPTIONS;

        return DriverManager.getConnection(url, username, password);
    }

    private static synchronized Properties properties() throws SQLException {
        if (cachedProperties == null) {
            Properties config = new Properties();

            if (Files.exists(CONFIG_PATH)) {
                try (InputStream input = Files.newInputStream(CONFIG_PATH)) {
                    config.load(input);
                } catch (IOException e) {
                    throw new SQLException("Gagal membaca config/db.properties.", e);
                }
            }
            cachedProperties = config;
        }
        return cachedProperties;
    }

    private static String databaseName(Properties config) throws SQLException {
        String name = config.getProperty("db.name", "kucekin").trim();
        if (!name.matches("[A-Za-z0-9_]+")) {
            throw new SQLException("Nama database pada config/db.properties tidak valid.");
        }
        return name;
    }
}