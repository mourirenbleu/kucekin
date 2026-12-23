package db;

import model.PricingUnit;
import model.ServiceType;
import model.UserRole;
import service.PasswordUtil;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DatabaseInitializer {
    private static final String SCHEMA_RESOURCE = "/db/kucekin.sql";
    private static final Path SCHEMA_FILE = Path.of("database", "kucekin.sql");

    private DatabaseInitializer() {}

    public static void initialize() throws Exception {
        DatabaseConnection.ensureDatabaseExists();

        try (Connection connection = DatabaseConnection.getConnection()) {
            createTables(connection);
            migratePaymentCashColumns(connection);
            seedUsers(connection);
            seedServices(connection);
        }
    }

    private static void createTables(Connection connection) throws IOException, SQLException {
        try (Statement statement = connection.createStatement()) {
            for (String sql : splitStatements(loadSchema())) {
                statement.execute(sql);
            }
        }
    }

    private static void migratePaymentCashColumns(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            for (String column : List.of("cash_received", "change_amount")) {
                if (!columnExists(connection, "payments", column)) {
                    statement.executeUpdate("ALTER TABLE payments ADD COLUMN "
                            + column + " DECIMAL(14,2) NULL");
                }
            }
        }
    }

    private static boolean columnExists(Connection connection, String table, String column)
            throws SQLException {
        try (ResultSet result = connection.getMetaData().getColumns(
                connection.getCatalog(), null, table, column)) {
            return result.next();
        }
    }

    static String loadSchema() throws IOException {
        try (InputStream input = DatabaseInitializer.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (input != null) {
                return new String(input.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        return Files.readString(SCHEMA_FILE, StandardCharsets.UTF_8);
    }

    static List<String> splitStatements(String schema) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        char quote = '\0';

        for (int i = 0; i < schema.length(); i++) {
            char ch = schema.charAt(i);
            char next = i + 1 < schema.length() ? schema.charAt(i + 1) : '\0';

            if (quote != '\0') {
                current.append(ch);
                if (ch == quote) {
                    if (quote == '\'' && next == '\'') {
                        current.append(next);
                        i++;
                    } else {
                        quote = '\0';
                    }
                }
                continue;
            }

            if (ch == '-' && next == '-') {
                int end = schema.indexOf('\n', i + 2);
                if (end == -1) break;
                i = end;
                current.append('\n');
            } else if (ch == '/' && next == '*') {
                int end = schema.indexOf("*/", i + 2);
                if (end == -1) break;
                i = end + 1;
            } else if (ch == ';') {
                addStatement(statements, current);
                current.setLength(0);
            } else {
                if (ch == '\'' || ch == '"' || ch == '`') {
                    quote = ch;
                }
                current.append(ch);
            }
        }

        addStatement(statements, current);
        return statements;
    }

    private static void addStatement(List<String> statements, StringBuilder current) {
        String sql = current.toString().trim();
        String upper = sql.toUpperCase(Locale.ROOT);

        if (!sql.isEmpty() && !upper.startsWith("CREATE DATABASE") && !upper.startsWith("USE ")) {
            statements.add(sql);
        }
    }

    private static void seedUsers(Connection connection) throws SQLException {
        String sql = "INSERT IGNORE INTO users(full_name,username,password_hash,role,is_active)"
                + " VALUES(?,?,?,?,TRUE)";

        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            addUser(ps, "Administrator Kucek.in", "admin", "admin123", UserRole.ADMIN);
            addUser(ps, "Kasir Kucek.in", "kasir", "kasir123", UserRole.STAFF);
        }
    }

    private static void addUser(PreparedStatement ps, String name, String username,
                                String password, UserRole role) throws SQLException {
        ps.setString(1, name);
        ps.setString(2, username);
        ps.setString(3, PasswordUtil.hash(password));
        ps.setString(4, role.name());
        ps.executeUpdate();
    }

    private static void seedServices(Connection connection) throws SQLException {
        addServiceIfMissing(connection, "Cuci Reguler", ServiceType.REGULAR, PricingUnit.KG,
                new BigDecimal("7000"), BigDecimal.ZERO, 3);
        addServiceIfMissing(connection, "Cuci Express", ServiceType.EXPRESS, PricingUnit.KG,
                new BigDecimal("12000"), new BigDecimal("3000"), 1);
        addServiceIfMissing(connection, "Dry Cleaning", ServiceType.DRY_CLEANING, PricingUnit.ITEM,
                new BigDecimal("25000"), BigDecimal.ZERO, 3);
    }

    private static void addServiceIfMissing(Connection connection, String name, ServiceType type,
                                            PricingUnit unit, BigDecimal price, BigDecimal fee,
                                            int days) throws SQLException {
        String checkSql = "SELECT service_id FROM services WHERE service_name=?";
        try (PreparedStatement check = connection.prepareStatement(checkSql)) {
            check.setString(1, name);
            try (ResultSet result = check.executeQuery()) {
                if (result.next()) return;
            }
        }

        String sql = "INSERT INTO services(service_name,service_type,pricing_unit,unit_price,"
                + "additional_fee,estimated_days,is_active) VALUES(?,?,?,?,?,?,TRUE)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, type.name());
            ps.setString(3, unit.name());
            ps.setBigDecimal(4, price);
            ps.setBigDecimal(5, fee);
            ps.setInt(6, days);
            ps.executeUpdate();
        }
    }
}