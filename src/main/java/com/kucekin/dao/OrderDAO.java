package com.kucekin.dao;

import com.kucekin.config.DatabaseConnection;
import com.kucekin.exception.InvalidOrderStatusException;
import com.kucekin.exception.KucekException;
import com.kucekin.model.*;
import com.kucekin.service.OrderCodeGenerator;
import com.kucekin.service.OrderService;

import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OrderDAO implements OrderService.OrderStore {
    public int createOrder(Order order, List<OrderDetail> details) throws SQLException {
        if (details == null || details.isEmpty()) throw new KucekException("Pesanan harus memiliki minimal satu layanan.");
        String insertOrder = "INSERT INTO orders(order_code,customer_id,staff_id,order_date,total_price,order_status,payment_status,notes) VALUES(?,?,?,?,?,?,?,?)";
        String insertDetail = "INSERT INTO order_details(order_id,service_id,quantity,pricing_unit,unit_price_snapshot,additional_fee_snapshot,subtotal) VALUES(?,?,?,?,?,?,?)";
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (order.getOrderCode() == null || order.getOrderCode().isBlank()) {
                    order.setOrderCode(reserveOrderCode(c, order.getOrderDate().toLocalDate()));
                }
                int orderId;
                try (PreparedStatement ps = c.prepareStatement(insertOrder, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, order.getOrderCode()); ps.setInt(2, order.getCustomerId()); ps.setInt(3, order.getStaffId());
                    ps.setTimestamp(4, Timestamp.valueOf(order.getOrderDate())); ps.setBigDecimal(5, order.getTotalPrice());
                    ps.setString(6, order.getOrderStatus().name()); ps.setString(7, order.getPaymentStatus().name());
                    ps.setString(8, order.getNotes()); ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("ID pesanan tidak berhasil dibuat.");
                        orderId = keys.getInt(1);
                    }
                }
                try (PreparedStatement ps = c.prepareStatement(insertDetail)) {
                    for (OrderDetail d : details) {
                        ps.setInt(1, orderId); ps.setInt(2, d.getServiceId()); ps.setBigDecimal(3, d.getQuantity());
                        ps.setString(4, d.getPricingUnit()); ps.setBigDecimal(5, d.getUnitPriceSnapshot());
                        ps.setBigDecimal(6, d.getAdditionalFeeSnapshot()); ps.setBigDecimal(7, d.getSubtotal()); ps.addBatch();
                    }
                    ps.executeBatch();
                }
                c.commit(); order.setOrderId(orderId); return orderId;
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException sql) throw sql;
                if (e instanceof RuntimeException runtime) throw runtime;
                throw new SQLException("Gagal menyimpan pesanan.", e);
            } finally { c.setAutoCommit(true); }
        }
    }

    public List<Order> findAll() throws SQLException {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT o.*, c.customer_name, c.phone_number AS customer_phone, u.full_name AS staff_name FROM orders o " +
                "JOIN customers c ON o.customer_id=c.customer_id JOIN users u ON o.staff_id=u.user_id ORDER BY o.order_date DESC";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapOrder(rs));
        }
        return list;
    }

    public List<Order> findUnpaidOrders() throws SQLException {
        List<Order> list = new ArrayList<>();
        String sql = "SELECT o.*,c.customer_name,c.phone_number AS customer_phone,u.full_name AS staff_name FROM orders o " +
                "JOIN customers c ON o.customer_id=c.customer_id JOIN users u ON o.staff_id=u.user_id " +
                "WHERE o.payment_status='UNPAID' ORDER BY o.order_date DESC";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapOrder(rs));
        }
        return list;
    }

    public Order findById(int orderId) throws SQLException {
        String sql = "SELECT o.*,c.customer_name,c.phone_number AS customer_phone,u.full_name AS staff_name, " +
                "p.payment_method AS saved_payment_method,p.cash_received AS saved_cash_received, " +
                "p.change_amount AS saved_change_amount,p.payment_date AS saved_payment_date " +
                "FROM orders o JOIN customers c ON o.customer_id=c.customer_id " +
                "JOIN users u ON o.staff_id=u.user_id LEFT JOIN payments p ON p.order_id=o.order_id WHERE o.order_id=?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Order order = mapOrder(rs);
                String savedMethod = rs.getString("saved_payment_method");
                if (savedMethod != null) order.setPaymentMethod(PaymentMethod.valueOf(savedMethod));
                order.setCashReceived(rs.getBigDecimal("saved_cash_received"));
                order.setChangeAmount(rs.getBigDecimal("saved_change_amount"));
                Timestamp paymentTimestamp = rs.getTimestamp("saved_payment_date");
                if (paymentTimestamp != null) order.setPaymentDate(paymentTimestamp.toLocalDateTime());
                order.setDetails(findDetails(c, orderId));
                return order;
            }
        }
    }

    public void updateStatus(int orderId, OrderStatus status) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                String current = null, pay = null;
                try (PreparedStatement ps = c.prepareStatement("SELECT order_status,payment_status FROM orders WHERE order_id=? FOR UPDATE")) {
                    ps.setInt(1, orderId); try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) throw new KucekException("Pesanan tidak ditemukan.");
                        current = rs.getString("order_status"); pay = rs.getString("payment_status");
                    }
                }
                OrderStatus old = OrderStatus.valueOf(current);
                if (!old.canMoveTo(status))
                    throw new InvalidOrderStatusException("Status harus diperbarui secara berurutan dari tahap sebelumnya.");
                if (status == OrderStatus.PICKED_UP && !"PAID".equals(pay))
                    throw new InvalidOrderStatusException("Pesanan harus dilunasi sebelum diambil.");
                try (PreparedStatement ps = c.prepareStatement("UPDATE orders SET order_status=? WHERE order_id=?")) {
                    ps.setString(1, status.name()); ps.setInt(2, orderId); ps.executeUpdate();
                }
                c.commit();
            } catch (Exception e) {
                c.rollback(); if (e instanceof SQLException sql) throw sql; if (e instanceof RuntimeException runtime) throw runtime; throw new SQLException(e);
            } finally { c.setAutoCommit(true); }
        }
    }

    /**
     * Atomically reserves the next daily sequence number. The upsert locks the
     * date row inside the order transaction, so concurrent cashiers cannot
     * receive the same code; the UNIQUE constraint on orders is the backstop.
     */
    private String reserveOrderCode(Connection c, LocalDate date) throws SQLException {
        String upsert = "INSERT INTO order_code_sequences(sequence_date,last_number) VALUES(?,LAST_INSERT_ID(1)) "
                + "ON DUPLICATE KEY UPDATE last_number=LAST_INSERT_ID(last_number+1)";
        try (PreparedStatement ps = c.prepareStatement(upsert)) {
            ps.setDate(1, Date.valueOf(date));
            ps.executeUpdate();
        }
        try (PreparedStatement ps = c.prepareStatement("SELECT LAST_INSERT_ID()");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next() || rs.getLong(1) < 1) throw new SQLException("Kode pesanan tidak berhasil dibuat.");
            return OrderCodeGenerator.format(date, rs.getLong(1));
        }
    }

    private List<OrderDetail> findDetails(Connection c, int orderId) throws SQLException {
        List<OrderDetail> details = new ArrayList<>();
        String sql = "SELECT d.*,s.service_name FROM order_details d JOIN services s ON d.service_id=s.service_id WHERE d.order_id=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId); try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) details.add(new OrderDetail(rs.getInt("order_detail_id"), rs.getInt("order_id"),
                        rs.getInt("service_id"), rs.getString("service_name"), rs.getBigDecimal("quantity"),
                        rs.getBigDecimal("unit_price_snapshot"), rs.getBigDecimal("additional_fee_snapshot"),
                        rs.getBigDecimal("subtotal"), rs.getString("pricing_unit")));
            }
        }
        return details;
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        Order o = new Order(rs.getInt("order_id"), rs.getString("order_code"), rs.getInt("customer_id"),
                rs.getInt("staff_id"), rs.getTimestamp("order_date").toLocalDateTime(), rs.getBigDecimal("total_price"),
                OrderStatus.valueOf(rs.getString("order_status")), PaymentStatus.valueOf(rs.getString("payment_status")));
        o.setCustomerName(rs.getString("customer_name")); o.setCustomerPhone(rs.getString("customer_phone")); o.setStaffName(rs.getString("staff_name"));
        o.setNotes(rs.getString("notes")); return o;
    }
}
