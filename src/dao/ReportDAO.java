package dao;

import db.DatabaseConnection;
import model.OrderStatus;

import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public class ReportDAO {
    public BigDecimal getRevenueByPeriod(LocalDate startDate, LocalDate endDate) throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount_paid),0) AS revenue FROM payments "
                + "WHERE payment_date>=? AND payment_date<?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindPeriod(ps, 1, startDate, endDate);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal("revenue");
            }
        }
    }

    public int getOrderCountByStatus(OrderStatus status) throws SQLException {
        String sql = "SELECT COUNT(*) FROM orders WHERE order_status=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public int getOrderCountByStatusForPeriod(OrderStatus status, LocalDate startDate,
                                               LocalDate endDate) throws SQLException {
        String sql = "SELECT COUNT(*) FROM orders WHERE order_status=? AND order_date>=? AND order_date<?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status.name());
            bindPeriod(ps, 2, startDate, endDate);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public int getCustomerCount() throws SQLException {
        return count("SELECT COUNT(*) FROM customers WHERE is_active=TRUE");
    }

    public int getActiveOrderCount() throws SQLException {
        return count("SELECT COUNT(*) FROM orders WHERE order_status<>'PICKED_UP'");
    }

    public int getOrderCount() throws SQLException {
        return count("SELECT COUNT(*) FROM orders");
    }

    public BigDecimal getAllTimeRevenue() throws SQLException {
        String sql = "SELECT COALESCE(SUM(amount_paid),0) FROM payments";
        try (Connection c = DatabaseConnection.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {
            rs.next();
            return rs.getBigDecimal(1);
        }
    }

    private int count(String sql) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             Statement s = c.createStatement();
             ResultSet rs = s.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private void bindPeriod(PreparedStatement ps, int index, LocalDate start, LocalDate end)
            throws SQLException {
        ps.setTimestamp(index, Timestamp.valueOf(start.atStartOfDay()));
        ps.setTimestamp(index + 1, Timestamp.valueOf(end.plusDays(1).atStartOfDay()));
    }
}