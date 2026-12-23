package dao;

import db.DatabaseConnection;
import exception.KucekException;
import exception.ValidationException;
import model.Payment;
import model.PaymentMethod;
import service.OrderService;

import java.math.BigDecimal;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PaymentDAO implements OrderService.PaymentStore {
    @Override
    public void recordPayment(Payment payment) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                validatePayment(c, payment);
                insertPayment(c, payment);
                markPaid(c, payment.getOrderId());
                c.commit();
            } catch (SQLException | RuntimeException e) {
                rollback(c, e);
                throw e;
            }
        }
    }

    private void validatePayment(Connection c, Payment payment) throws SQLException {
        String sql = "SELECT payment_status,total_price FROM orders WHERE order_id=? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, payment.getOrderId());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new KucekException("Pesanan tidak ditemukan.");
                }
                if ("PAID".equals(rs.getString("payment_status"))) {
                    throw new KucekException("Pesanan ini sudah dibayar.");
                }
                BigDecimal total = rs.getBigDecimal("total_price");
                if (payment.getAmountPaid().compareTo(total) != 0) {
                    throw new ValidationException("Nominal pembayaran harus sama dengan total pesanan.");
                }
            }
        }
    }

    private void insertPayment(Connection c, Payment payment) throws SQLException {
        String sql = "INSERT INTO payments(order_id,amount_paid,payment_date,payment_method,"
                + "cash_received,change_amount) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, payment.getOrderId());
            ps.setBigDecimal(2, payment.getAmountPaid());
            ps.setTimestamp(3, Timestamp.valueOf(payment.getPaymentDate()));
            ps.setString(4, payment.getPaymentMethod().name());
            setNullableAmount(ps, 5, payment.getCashReceived());
            setNullableAmount(ps, 6, payment.getChangeAmount());
            ps.executeUpdate();
        }
    }

    private void setNullableAmount(PreparedStatement ps, int index, BigDecimal amount) throws SQLException {
        if (amount == null) ps.setNull(index, Types.DECIMAL);
        else ps.setBigDecimal(index, amount);
    }

    private void markPaid(Connection c, int orderId) throws SQLException {
        String sql = "UPDATE orders SET payment_status='PAID' WHERE order_id=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            ps.executeUpdate();
        }
    }

    private void rollback(Connection c, Exception cause) {
        try {
            c.rollback();
        } catch (SQLException error) {
            cause.addSuppressed(error);
        }
    }

    public Payment findByOrderId(int orderId) throws SQLException {
        String sql = "SELECT * FROM payments WHERE order_id=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<Payment> findAll() throws SQLException {
        List<Payment> payments = new ArrayList<>();
        String sql = "SELECT * FROM payments ORDER BY payment_date DESC";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) payments.add(map(rs));
        }
        return payments;
    }

    private Payment map(ResultSet rs) throws SQLException {
        Payment payment = new Payment(rs.getInt("payment_id"), rs.getInt("order_id"),
                rs.getBigDecimal("amount_paid"), rs.getTimestamp("payment_date").toLocalDateTime(),
                PaymentMethod.valueOf(rs.getString("payment_method")));
        payment.setCashReceived(rs.getBigDecimal("cash_received"));
        payment.setChangeAmount(rs.getBigDecimal("change_amount"));
        return payment;
    }
}