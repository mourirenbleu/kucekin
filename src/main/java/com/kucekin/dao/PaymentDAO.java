package com.kucekin.dao;

import com.kucekin.config.DatabaseConnection;
import com.kucekin.model.Payment;
import com.kucekin.exception.KucekException;
import com.kucekin.exception.ValidationException;
import com.kucekin.model.PaymentMethod;
import com.kucekin.service.OrderService;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PaymentDAO implements OrderService.PaymentStore {
    public void recordPayment(Payment payment) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                String status; java.math.BigDecimal total;
                try (PreparedStatement ps = c.prepareStatement("SELECT payment_status,total_price FROM orders WHERE order_id=? FOR UPDATE")) {
                    ps.setInt(1, payment.getOrderId()); try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new KucekException("Pesanan tidak ditemukan.");
                        status = rs.getString("payment_status"); total = rs.getBigDecimal("total_price");
                    }
                }
                if ("PAID".equals(status)) throw new KucekException("Pesanan ini sudah dibayar.");
                if (payment.getAmountPaid().compareTo(total) != 0) throw new ValidationException("Nominal pembayaran harus sama dengan total pesanan.");
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO payments(order_id,amount_paid,payment_date,payment_method,cash_received,change_amount) VALUES(?,?,?,?,?,?)")) {
                    ps.setInt(1, payment.getOrderId()); ps.setBigDecimal(2, payment.getAmountPaid());
                    ps.setTimestamp(3, Timestamp.valueOf(payment.getPaymentDate())); ps.setString(4, payment.getPaymentMethod().name());
                    if (payment.getCashReceived() == null) ps.setNull(5, Types.DECIMAL); else ps.setBigDecimal(5, payment.getCashReceived());
                    if (payment.getChangeAmount() == null) ps.setNull(6, Types.DECIMAL); else ps.setBigDecimal(6, payment.getChangeAmount());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE orders SET payment_status='PAID' WHERE order_id=?")) {
                    ps.setInt(1, payment.getOrderId()); ps.executeUpdate();
                }
                c.commit();
            } catch (Exception e) {
                c.rollback(); if (e instanceof SQLException sql) throw sql; if (e instanceof RuntimeException runtime) throw runtime; throw new SQLException("Pembayaran gagal.", e);
            } finally { c.setAutoCommit(true); }
        }
    }
    public Payment findByOrderId(int orderId) throws SQLException {
        String sql = "SELECT * FROM payments WHERE order_id=?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId); try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }
    public List<Payment> findAll() throws SQLException {
        List<Payment> result = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement("SELECT * FROM payments ORDER BY payment_date DESC"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(map(rs));
        }
        return result;
    }
    private Payment map(ResultSet rs) throws SQLException {
        Payment payment = new Payment(rs.getInt("payment_id"), rs.getInt("order_id"), rs.getBigDecimal("amount_paid"),
                rs.getTimestamp("payment_date").toLocalDateTime(), PaymentMethod.valueOf(rs.getString("payment_method")));
        payment.setCashReceived(rs.getBigDecimal("cash_received"));
        payment.setChangeAmount(rs.getBigDecimal("change_amount"));
        return payment;
    }
}
