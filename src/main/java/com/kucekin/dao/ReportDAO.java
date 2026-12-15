package com.kucekin.dao;

import com.kucekin.config.DatabaseConnection;
import com.kucekin.model.OrderStatus;
import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class ReportDAO {
    public BigDecimal getRevenueByPeriod(LocalDate startDate, LocalDate endDate) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount_paid),0) AS revenue FROM payments WHERE payment_date>=? AND payment_date<?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(startDate.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getBigDecimal("revenue"); }
        }
    }
    public int getOrderCountByStatus(OrderStatus status) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM orders WHERE order_status=?")) {
            ps.setString(1, status.name()); try (ResultSet rs = ps.executeQuery()) { rs.next(); return rs.getInt(1); }
        }
    }

    public int getOrderCountByStatusForPeriod(OrderStatus status, LocalDate startDate,
                                               LocalDate endDate) throws SQLException {
        String sql = "SELECT COUNT(*) FROM orders WHERE order_status=? AND order_date>=? AND order_date<?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setTimestamp(2, Timestamp.valueOf(startDate.atStartOfDay()));
            ps.setTimestamp(3, Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
    public int getCustomerCount() throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM customers WHERE is_active=TRUE")) { rs.next(); return rs.getInt(1); }
    }
    public int getActiveOrderCount() throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM orders WHERE order_status<>'PICKED_UP'")) { rs.next(); return rs.getInt(1); }
    }
    public BigDecimal getAllTimeRevenue() throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COALESCE(SUM(amount_paid),0) FROM payments")) { rs.next(); return rs.getBigDecimal(1); }
    }
    public int getOrderCount() throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM orders")) { rs.next(); return rs.getInt(1); }
    }
}
