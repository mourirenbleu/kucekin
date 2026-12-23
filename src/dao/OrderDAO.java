package dao;

import db.DatabaseConnection;
import exception.InvalidOrderStatusException;
import exception.KucekException;
import model.*;
import service.OrderCodeGenerator;
import service.OrderService;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrderDAO implements OrderService.OrderStore {
    private static final String SELECT_ORDERS =
            "SELECT o.*, c.customer_name, c.phone_number AS customer_phone, u.full_name AS staff_name "
            + "FROM orders o JOIN customers c ON o.customer_id=c.customer_id "
            + "JOIN users u ON o.staff_id=u.user_id ";

    @Override
    public int createOrder(Order order, List<OrderDetail> details) throws SQLException {
        if (details == null || details.isEmpty()) {
            throw new KucekException("Pesanan harus memiliki minimal satu layanan.");
        }

        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (order.getOrderCode() == null || order.getOrderCode().isBlank()) {
                    order.setOrderCode(reserveOrderCode(c, order.getOrderDate().toLocalDate()));
                }

                int orderId = insertOrder(c, order);
                insertDetails(c, orderId, details);
                c.commit();
                order.setOrderId(orderId);
                return orderId;
            } catch (SQLException | RuntimeException e) {
                rollback(c, e);
                throw e;
            }
        }
    }

    private int insertOrder(Connection c, Order order) throws SQLException {
        String sql = "INSERT INTO orders(order_code,customer_id,staff_id,order_date,total_price,"
                + "order_status,payment_status,notes) VALUES(?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, order.getOrderCode());
            ps.setInt(2, order.getCustomerId());
            ps.setInt(3, order.getStaffId());
            ps.setTimestamp(4, Timestamp.valueOf(order.getOrderDate()));
            ps.setBigDecimal(5, order.getTotalPrice());
            ps.setString(6, order.getOrderStatus().name());
            ps.setString(7, order.getPaymentStatus().name());
            ps.setString(8, order.getNotes());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("ID pesanan tidak berhasil dibuat.");
                return keys.getInt(1);
            }
        }
    }

    private void insertDetails(Connection c, int orderId, List<OrderDetail> details) throws SQLException {
        String sql = "INSERT INTO order_details(order_id,service_id,quantity,pricing_unit,"
                + "unit_price_snapshot,additional_fee_snapshot,subtotal) VALUES(?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (OrderDetail detail : details) {
                ps.setInt(1, orderId);
                ps.setInt(2, detail.getServiceId());
                ps.setBigDecimal(3, detail.getQuantity());
                ps.setString(4, detail.getPricingUnit());
                ps.setBigDecimal(5, detail.getUnitPriceSnapshot());
                ps.setBigDecimal(6, detail.getAdditionalFeeSnapshot());
                ps.setBigDecimal(7, detail.getSubtotal());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    @Override
    public List<Order> findAll() throws SQLException {
        return findOrders(false);
    }

    @Override
    public List<Order> findUnpaidOrders() throws SQLException {
        return findOrders(true);
    }

    private List<Order> findOrders(boolean unpaidOnly) throws SQLException {
        String sql = SELECT_ORDERS + (unpaidOnly ? "WHERE o.payment_status='UNPAID' " : "")
                + "ORDER BY o.order_date DESC";
        List<Order> orders = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) orders.add(mapOrder(rs));
        }
        return orders;
    }

    @Override
    public Order findById(int orderId) throws SQLException {
        String sql = "SELECT o.*,c.customer_name,c.phone_number AS customer_phone,u.full_name AS staff_name, "
                + "p.payment_method AS saved_payment_method,p.cash_received AS saved_cash_received, "
                + "p.change_amount AS saved_change_amount,p.payment_date AS saved_payment_date "
                + "FROM orders o JOIN customers c ON o.customer_id=c.customer_id "
                + "JOIN users u ON o.staff_id=u.user_id LEFT JOIN payments p ON p.order_id=o.order_id "
                + "WHERE o.order_id=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            Order order;
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                order = mapOrder(rs);
                mapPayment(rs, order);
            }
            order.setDetails(findDetails(c, orderId));
            return order;
        }
    }

    private void mapPayment(ResultSet rs, Order order) throws SQLException {
        String method = rs.getString("saved_payment_method");
        if (method != null) order.setPaymentMethod(PaymentMethod.valueOf(method));

        order.setCashReceived(rs.getBigDecimal("saved_cash_received"));
        order.setChangeAmount(rs.getBigDecimal("saved_change_amount"));
        Timestamp timestamp = rs.getTimestamp("saved_payment_date");
        if (timestamp != null) order.setPaymentDate(timestamp.toLocalDateTime());
    }

    @Override
    public void updateStatus(int orderId, OrderStatus status) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                validateStatusChange(c, orderId, status);
                String sql = "UPDATE orders SET order_status=? WHERE order_id=?";
                try (PreparedStatement ps = c.prepareStatement(sql)) {
                    ps.setString(1, status.name());
                    ps.setInt(2, orderId);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                rollback(c, e);
                throw e;
            }
        }
    }

    private void validateStatusChange(Connection c, int orderId, OrderStatus target) throws SQLException {
        String sql = "SELECT order_status,payment_status FROM orders WHERE order_id=? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) throw new KucekException("Pesanan tidak ditemukan.");

                OrderStatus current = OrderStatus.valueOf(rs.getString("order_status"));
                if (!current.canMoveTo(target)) {
                    throw new InvalidOrderStatusException(
                            "Status harus diperbarui secara berurutan dari tahap sebelumnya.");
                }
                if (target == OrderStatus.PICKED_UP && !"PAID".equals(rs.getString("payment_status"))) {
                    throw new InvalidOrderStatusException("Pesanan harus dilunasi sebelum diambil.");
                }
            }
        }
    }

    private String reserveOrderCode(Connection c, LocalDate date) throws SQLException {
        String sql = "INSERT INTO order_code_sequences(sequence_date,last_number) VALUES(?,LAST_INSERT_ID(1)) "
                + "ON DUPLICATE KEY UPDATE last_number=LAST_INSERT_ID(last_number+1)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(date));
            ps.executeUpdate();
        }

        try (PreparedStatement ps = c.prepareStatement("SELECT LAST_INSERT_ID()");
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next() || rs.getLong(1) < 1) {
                throw new SQLException("Kode pesanan tidak berhasil dibuat.");
            }
            return OrderCodeGenerator.format(date, rs.getLong(1));
        }
    }

    private List<OrderDetail> findDetails(Connection c, int orderId) throws SQLException {
        List<OrderDetail> details = new ArrayList<>();
        String sql = "SELECT d.*,s.service_name FROM order_details d JOIN services s ON d.service_id=s.service_id WHERE d.order_id=?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, orderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) details.add(new OrderDetail(
                        rs.getInt("order_detail_id"), rs.getInt("order_id"), rs.getInt("service_id"),
                        rs.getString("service_name"), rs.getBigDecimal("quantity"),
                        rs.getBigDecimal("unit_price_snapshot"), rs.getBigDecimal("additional_fee_snapshot"),
                        rs.getBigDecimal("subtotal"), rs.getString("pricing_unit")));
            }
        }
        return details;
    }

    private Order mapOrder(ResultSet rs) throws SQLException {
        Order order = new Order(rs.getInt("order_id"), rs.getString("order_code"), rs.getInt("customer_id"),
                rs.getInt("staff_id"), rs.getTimestamp("order_date").toLocalDateTime(), rs.getBigDecimal("total_price"),
                OrderStatus.valueOf(rs.getString("order_status")), PaymentStatus.valueOf(rs.getString("payment_status")));
        order.setCustomerName(rs.getString("customer_name"));
        order.setCustomerPhone(rs.getString("customer_phone"));
        order.setStaffName(rs.getString("staff_name"));
        order.setNotes(rs.getString("notes"));
        return order;
    }

    private void rollback(Connection c, Exception cause) {
        try {
            c.rollback();
        } catch (SQLException error) {
            cause.addSuppressed(error);
        }
    }
}