package com.kucekin.config;

import com.kucekin.service.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.math.BigDecimal;

public final class DatabaseInitializer {
    private DatabaseInitializer() {}

    public static void initialize() throws Exception {
        try (Connection c = DatabaseConnection.getConnection(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS users (" +
                    "user_id INT AUTO_INCREMENT PRIMARY KEY, full_name VARCHAR(120) NOT NULL," +
                    "username VARCHAR(60) NOT NULL UNIQUE, password_hash CHAR(64) NOT NULL," +
                    "role VARCHAR(20) NOT NULL, is_active BOOLEAN NOT NULL DEFAULT TRUE," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP) ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS customers (" +
                    "customer_id INT AUTO_INCREMENT PRIMARY KEY, customer_name VARCHAR(120) NOT NULL," +
                    "phone_number VARCHAR(30) NOT NULL, address VARCHAR(255), is_active BOOLEAN NOT NULL DEFAULT TRUE," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP) ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS services (" +
                    "service_id INT AUTO_INCREMENT PRIMARY KEY, service_name VARCHAR(120) NOT NULL," +
                    "service_type VARCHAR(30) NOT NULL, pricing_unit VARCHAR(10) NOT NULL," +
                    "unit_price DECIMAL(14,2) NOT NULL, additional_fee DECIMAL(14,2) NOT NULL DEFAULT 0," +
                    "estimated_days INT NOT NULL DEFAULT 1, is_active BOOLEAN NOT NULL DEFAULT TRUE) ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS orders (" +
                    "order_id INT AUTO_INCREMENT PRIMARY KEY, order_code VARCHAR(40) NOT NULL UNIQUE," +
                    "customer_id INT NOT NULL, staff_id INT NOT NULL, order_date DATETIME NOT NULL," +
                    "total_price DECIMAL(14,2) NOT NULL, order_status VARCHAR(30) NOT NULL," +
                    "payment_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID', notes VARCHAR(500)," +
                    "CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers(customer_id)," +
                    "CONSTRAINT fk_orders_staff FOREIGN KEY (staff_id) REFERENCES users(user_id)) ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS order_details (" +
                    "order_detail_id INT AUTO_INCREMENT PRIMARY KEY, order_id INT NOT NULL, service_id INT NOT NULL," +
                    "quantity DECIMAL(12,3) NOT NULL, pricing_unit VARCHAR(10) NOT NULL," +
                    "unit_price_snapshot DECIMAL(14,2) NOT NULL, additional_fee_snapshot DECIMAL(14,2) NOT NULL," +
                    "subtotal DECIMAL(14,2) NOT NULL," +
                    "CONSTRAINT fk_detail_order FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE," +
                    "CONSTRAINT fk_detail_service FOREIGN KEY (service_id) REFERENCES services(service_id)) ENGINE=InnoDB");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS payments (" +
                    "payment_id INT AUTO_INCREMENT PRIMARY KEY, order_id INT NOT NULL UNIQUE," +
                    "amount_paid DECIMAL(14,2) NOT NULL, payment_date DATETIME NOT NULL," +
                    "payment_method VARCHAR(20) NOT NULL," +
                    "CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders(order_id)) ENGINE=InnoDB");
        }
        seedUsers();
        seedServices();
    }

    private static void seedUsers() throws Exception {
        String sql = "INSERT IGNORE INTO users(full_name,username,password_hash,role,is_active) VALUES(?,?,?,?,TRUE)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, "Administrator Kucek.in"); ps.setString(2, "admin");
            ps.setString(3, PasswordUtil.hash("admin123")); ps.setString(4, "ADMIN"); ps.executeUpdate();
            ps.setString(1, "Kasir Kucek.in"); ps.setString(2, "kasir");
            ps.setString(3, PasswordUtil.hash("kasir123")); ps.setString(4, "STAFF"); ps.executeUpdate();
        }
    }

    private static void seedServices() throws Exception {
        try (Connection c = DatabaseConnection.getConnection()) {
            addServiceIfMissing(c, "Cuci Reguler", "REGULAR", "KG", new BigDecimal("7000"), BigDecimal.ZERO, 3);
            addServiceIfMissing(c, "Cuci Express", "EXPRESS", "KG", new BigDecimal("12000"), new BigDecimal("3000"), 1);
            addServiceIfMissing(c, "Dry Cleaning", "DRY_CLEANING", "ITEM", new BigDecimal("25000"), BigDecimal.ZERO, 3);
        }
    }
    private static void addServiceIfMissing(Connection c, String name, String type, String unit,
                                            BigDecimal price, BigDecimal fee, int days) throws Exception {
        try (PreparedStatement check = c.prepareStatement("SELECT service_id FROM services WHERE service_name=?")) {
            check.setString(1, name);
            try (java.sql.ResultSet rs = check.executeQuery()) { if (rs.next()) return; }
        }
        String sql = "INSERT INTO services(service_name,service_type,pricing_unit,unit_price,additional_fee,estimated_days,is_active) VALUES(?,?,?,?,?,?,TRUE)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, name); ps.setString(2, type); ps.setString(3, unit);
            ps.setBigDecimal(4, price); ps.setBigDecimal(5, fee); ps.setInt(6, days); ps.executeUpdate();
        }
    }
}
