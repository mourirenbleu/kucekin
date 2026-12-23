package service;

import dao.OrderDAO;
import dao.PaymentDAO;
import exception.InvalidOrderStatusException;
import exception.KucekException;
import exception.ValidationException;
import model.Customer;
import model.LaundryService;
import model.Order;
import model.OrderDetail;
import model.OrderStatus;
import model.Payment;
import model.PaymentMethod;
import model.PaymentStatus;
import model.User;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Supplier;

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
        List<OrderDetail> details = List.of(detail);
        order.setDetails(details);
        orderStore.createOrder(order, details);
        return order;
    }

    public List<Order> listOrders() throws SQLException { return orderStore.findAll(); }

    public List<Order> listUnpaidOrders() throws SQLException { return orderStore.findUnpaidOrders(); }

    public Order findOrder(int orderId) throws SQLException {
        InputValidator.requirePositiveId(orderId, "Pesanan");
        Order order = orderStore.findById(orderId);
        if (order == null) throw new KucekException("Pesanan tidak ditemukan.");
        return order;
    }

    public Order advanceStatus(int orderId, OrderStatus target) throws SQLException {
        return transition(findOrder(orderId), target);
    }

    public Order advanceToNextStatus(int orderId) throws SQLException {
        Order order = findOrder(orderId);
        OrderStatus next = order.getOrderStatus().next();
        if (next == null) {
            throw new InvalidOrderStatusException("Pesanan sudah selesai dan tidak dapat diperbarui lagi.");
        }
        return transition(order, next);
    }

    private Order transition(Order order, OrderStatus target) throws SQLException {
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
        return order;
    }

    public Payment recordPayment(int orderId, PaymentMethod method) throws SQLException {
        Order order = findOrder(orderId);
        return savePayment(order, method, order.getTotalPrice());
    }

    public Payment recordPayment(int orderId, PaymentMethod method, BigDecimal cashReceived) throws SQLException {
        return savePayment(findOrder(orderId), method, cashReceived);
    }

    private Payment savePayment(Order order, PaymentMethod method, BigDecimal cashReceived) throws SQLException {
        int orderId = order.getOrderId();
        BigDecimal total = order.getTotalPrice();
        InputValidator.validatePayment(orderId, total, method);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new KucekException("Pesanan ini sudah dibayar.");
        }

        boolean cash = method == PaymentMethod.CASH;
        if (cash && (cashReceived == null || cashReceived.compareTo(total) < 0)) {
            throw new ValidationException("Uang diterima tidak boleh kurang dari total pembayaran.");
        }

        Payment payment = new Payment(0, orderId, total, clock.get(), method);
        if (cash) {
            payment.setCashReceived(cashReceived);
            payment.setChangeAmount(cashReceived.subtract(total));
        }
        paymentStore.recordPayment(payment);
        order.setPaymentStatus(PaymentStatus.PAID);
        return payment;
    }
}