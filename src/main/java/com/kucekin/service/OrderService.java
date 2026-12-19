package com.kucekin.service;

import com.kucekin.dao.OrderDAO;
import com.kucekin.dao.PaymentDAO;
import com.kucekin.exception.InvalidOrderStatusException;
import com.kucekin.exception.KucekException;
import com.kucekin.model.Customer;
import com.kucekin.model.LaundryService;
import com.kucekin.model.Order;
import com.kucekin.model.OrderDetail;
import com.kucekin.model.OrderStatus;
import com.kucekin.model.Payment;
import com.kucekin.model.PaymentMethod;
import com.kucekin.model.PaymentStatus;
import com.kucekin.model.User;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

/**
 * Order and payment use cases. The DAO remains responsible for transactions and
 * for atomically reserving the sequential order code inside that transaction.
 */
public class OrderService {
    public interface OrderStore {
        int createOrder(Order order, List<OrderDetail> details) throws SQLException;
        List<Order> findAll() throws SQLException;
        List<Order> findUnpaidOrders() throws SQLException;
        Order findById(int orderId) throws SQLException;
        void updateStatus(int orderId, OrderStatus status) throws SQLException;
    }

    public interface PaymentStore {
        void recordPayment(Payment payment) throws SQLException;
    }

    private final OrderStore orderStore;
    private final PaymentStore paymentStore;
    private final Supplier<LocalDateTime> clock;

    public OrderService() { this(new OrderDAO(), new PaymentDAO(), LocalDateTime::now); }

    public OrderService(OrderStore orderStore, PaymentStore paymentStore) {
        this(orderStore, paymentStore, LocalDateTime::now);
    }

    public OrderService(OrderStore orderStore, PaymentStore paymentStore,
                        Supplier<LocalDateTime> clock) {
        this.orderStore = orderStore;
        this.paymentStore = paymentStore;
        this.clock = clock;
    }

    public Order createOrder(User actor, Customer customer, LaundryService service,
                             BigDecimal quantity, String notes) throws SQLException {
        String normalizedNotes = InputValidator.validateOrder(actor, customer, service, quantity, notes);
        BigDecimal subtotal = service.calculatePrice(quantity);
        Order order = new Order(0, null, customer.getCustomerId(), actor.getUserId(), clock.get(),
                subtotal, OrderStatus.RECEIVED, PaymentStatus.UNPAID);
        order.setNotes(normalizedNotes);
        OrderDetail detail = new OrderDetail(0, 0, service.getServiceId(), service.getServiceName(),
                quantity, service.getUnitPrice(), service.getAdditionalFee(), subtotal,
                service.getPricingUnit().name());
        order.setDetails(List.of(detail));
        orderStore.createOrder(order, order.getDetails());
        return order;
    }

    public List<Order> listOrders() throws SQLException { return orderStore.findAll(); }

    /** Returns only orders that have not been paid; used by the cashier payment screen. */
    public List<Order> listUnpaidOrders() throws SQLException { return orderStore.findUnpaidOrders(); }

    public Order findOrder(int orderId) throws SQLException {
        InputValidator.requirePositiveId(orderId, "Pesanan");
        Order order = orderStore.findById(orderId);
        if (order == null) throw new KucekException("Pesanan tidak ditemukan.");
        return order;
    }

    public Order advanceStatus(int orderId, OrderStatus target) throws SQLException {
        Order order = findOrder(orderId);
        transition(order, target);
        return order;
    }

    public Order advanceToNextStatus(int orderId) throws SQLException {
        Order order = findOrder(orderId);
        OrderStatus next = order.getOrderStatus().next();
        if (next == null) {
            throw new InvalidOrderStatusException("Pesanan sudah selesai dan tidak dapat diperbarui lagi.");
        }
        transition(order, next);
        return order;
    }

    private void transition(Order order, OrderStatus target) throws SQLException {
        OrderStatus current = order.getOrderStatus();
        if (!current.canMoveTo(target)) {
            String targetLabel = target == null ? "-" : target.getLabel();
            throw new InvalidOrderStatusException(
                    "Status harus diperbarui secara berurutan: " + current.getLabel()
                            + " tidak dapat langsung menjadi " + targetLabel + ".");
        }
        if (target == OrderStatus.PICKED_UP && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new InvalidOrderStatusException("Pesanan harus dilunasi sebelum diambil.");
        }
        orderStore.updateStatus(order.getOrderId(), target);
        order.setOrderStatus(target);
    }

    /** Backward-compatible overload: non-cash callers pay the exact total. */
    public Payment recordPayment(int orderId, PaymentMethod method) throws SQLException {
        Order order = findOrder(orderId);
        return recordPayment(orderId, method, order.getTotalPrice());
    }

    /**
     * Records full payment. For cash, cashReceived is the tendered amount;
     * amountPaid remains the order total because the database stores the
     * amount applied to the invoice, not the physical notes handed over.
     */
    public Payment recordPayment(int orderId, PaymentMethod method,
                                 BigDecimal cashReceived) throws SQLException {
        Order order = findOrder(orderId);
        InputValidator.validatePayment(orderId, order.getTotalPrice(), method);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new KucekException("Pesanan ini sudah dibayar.");
        }
        BigDecimal total = order.getTotalPrice();
        BigDecimal tendered = method == PaymentMethod.CASH ? cashReceived : total;
        if (tendered == null || tendered.compareTo(total) < 0) {
            throw new com.kucekin.exception.ValidationException(
                    "Uang diterima tidak boleh kurang dari total pembayaran.");
        }
        Payment payment = new Payment(0, orderId, total, clock.get(), method);
        payment.setCashReceived(tendered);
        payment.setChangeAmount(method == PaymentMethod.CASH
                ? tendered.subtract(total) : BigDecimal.ZERO);
        paymentStore.recordPayment(payment);
        order.setPaymentStatus(PaymentStatus.PAID);
        return payment;
    }
}
