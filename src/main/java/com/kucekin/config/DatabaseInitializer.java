package com.kucekin.config;

import com.kucekin.model.PricingUnit;
import com.kucekin.model.ServiceType;
import com.kucekin.model.UserRole;
import com.kucekin.service.PasswordUtil;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Initializes the database from the one canonical schema file,
 * {@code database/kucekin.sql} (packaged as {@code /db/kucekin.sql}).
 * Do not copy table definitions into Java; edit that SQL file instead.
 */
public final class DatabaseInitializer {
    private static final String SCHEMA_RESOURCE = "/db/kucekin.sql";
    private static final Path SCHEMA_FILE = Path.of("database", "kucekin.sql");

    private DatabaseInitializer() {}

    public static void initialize() throws Exception {
        DatabaseConnection.ensureDatabaseExists();
        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement()) {
            for (String sql : splitStatements(loadSchema())) {
                statement.execute(sql);
            }
        }
        migratePaymentCashColumns();
        seedUsers();
        seedServices();
    }


    /** Adds cash tender/change columns to databases created by older versions. */
    private static void migratePaymentCashColumns() throws Exception {
        try (Connection c = DatabaseConnection.getConnection(); Statement st = c.createStatement()) {
            if (!columnExists(c, "payments", "cash_received")) {
                st.executeUpdate("ALTER TABLE payments ADD COLUMN cash_received DECIMAL(14,2) NULL");
            }
            if (!columnExists(c, "payments", "change_amount")) {
                st.executeUpdate("ALTER TABLE payments ADD COLUMN change_amount DECIMAL(14,2) NULL");
            }
        }
    }

    private static boolean columnExists(Connection c, String table, String column) throws Exception {
        try (ResultSet rs = c.getMetaData().getColumns(c.getCatalog(), null, table, column)) {
            return rs.next();
        }
    }

    static String loadSchema() throws IOException {
        try (InputStream input = DatabaseInitializer.class.getResourceAsStream(SCHEMA_RESOURCE)) {
            if (input != null) return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
        return Files.readString(SCHEMA_FILE, StandardCharsets.UTF_8);
    }

    /**
     * Splits the canonical schema into executable statements. CREATE DATABASE
     * and USE are skipped because the configured database is already selected;
     * they remain in the file so it can also be run manually in MySQL.
     */
    static List<String> splitStatements(String schema) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inSingleQuote = false;
        boolean inDoubleQuote = false;
        boolean inBacktick = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;

        for (int i = 0; i < schema.length(); i++) {
            char ch = schema.charAt(i);
            char next = i + 1 < schema.length() ? schema.charAt(i + 1) : '\0';

            if (inLineComment) {
                if (ch == '\n') { inLineComment = false; current.append(ch); }
                continue;
            }
            if (inBlockComment) {
                if (ch == '*' && next == '/') { inBlockComment = false; i++; }
                continue;
            }
            if (!inSingleQuote && !inDoubleQuote && !inBacktick) {
                if (ch == '-' && next == '-') { inLineComment = true; i++; continue; }
                if (ch == '/' && next == '*') { inBlockComment = true; i++; continue; }
                if (ch == ';') {
                    addStatement(statements, current);
                    current.setLength(0);
                    continue;
                }
            }
            current.append(ch);
            if (ch == '\'' && !inDoubleQuote && !inBacktick) {
                if (inSingleQuote && next == '\'') { current.append(next); i++; }
                else inSingleQuote = !inSingleQuote;
            } else if (ch == '"' && !inSingleQuote && !inBacktick) {
                inDoubleQuote = !inDoubleQuote;
            } else if (ch == '`' && !inSingleQuote && !inDoubleQuote) {
                inBacktick = !inBacktick;
            }
        }
        addStatement(statements, current);
        return statements;
    }

    private static void addStatement(List<String> statements, StringBuilder current) {
        String sql = current.toString().trim();
        if (sql.isEmpty()) return;
        String upper = sql.toUpperCase();
        if (upper.startsWith("CREATE DATABASE") || upper.startsWith("USE ")) return;
        statements.add(sql);
    }

    private static void seedUsers() throws Exception {
        String sql = "INSERT IGNORE INTO users(full_name,username,password_hash,role,is_active) VALUES(?,?,?,?,TRUE)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, "Administrator Kucek.in"); ps.setString(2, "admin");
            ps.setString(3, PasswordUtil.hash("admin123")); ps.setString(4, UserRole.ADMIN.name()); ps.executeUpdate();
            ps.setString(1, "Kasir Kucek.in"); ps.setString(2, "kasir");
            ps.setString(3, PasswordUtil.hash("kasir123")); ps.setString(4, UserRole.STAFF.name()); ps.executeUpdate();
        }
    }

    private static void seedServices() throws Exception {
        try (Connection c = DatabaseConnection.getConnection()) {
            addServiceIfMissing(c, "Cuci Reguler", ServiceType.REGULAR, PricingUnit.KG,
                    new BigDecimal("7000"), BigDecimal.ZERO, 3);
            addServiceIfMissing(c, "Cuci Express", ServiceType.EXPRESS, PricingUnit.KG,
                    new BigDecimal("12000"), new BigDecimal("3000"), 1);
            addServiceIfMissing(c, "Dry Cleaning", ServiceType.DRY_CLEANING, PricingUnit.ITEM,
                    new BigDecimal("25000"), BigDecimal.ZERO, 3);
        }
    }

    private static void addServiceIfMissing(Connection c, String name, ServiceType type, PricingUnit unit,
                                            BigDecimal price, BigDecimal fee, int days) throws Exception {
        try (PreparedStatement check = c.prepareStatement("SELECT service_id FROM services WHERE service_name=?")) {
            check.setString(1, name);
            try (ResultSet rs = check.executeQuery()) { if (rs.next()) return; }
        }
        String sql = "INSERT INTO services(service_name,service_type,pricing_unit,unit_price,additional_fee,estimated_days,is_active) VALUES(?,?,?,?,?,?,TRUE)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name); ps.setString(2, type.name()); ps.setString(3, unit.name());
            ps.setBigDecimal(4, price); ps.setBigDecimal(5, fee); ps.setInt(6, days); ps.executeUpdate();
        }
    }
}
