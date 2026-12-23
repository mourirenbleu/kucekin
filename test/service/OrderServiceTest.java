package service;

import exception.InvalidOrderStatusException;
import exception.ValidationException;
import model.Customer;
import model.ExpressWash;
import model.Order;
import model.OrderDetail;
import model.OrderStatus;
import model.Payment;
import model.PaymentMethod;
import model.PaymentStatus;
import model.PricingUnit;
import model.Staff;
import model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderServiceTest {
    private static class FakeOrderStore implements OrderService.OrderStore {
        Order stored;
        OrderStatus updatedStatus;

        @Override public int createOrder(Order order, List<OrderDetail> details) {
            order.setOrderId(99);
            order.setOrderCode(OrderCodeGenerator.format(order.getOrderDate().toLocalDate(), 1));
            stored = order;
            return 99;
        }
        @Override public List<Order> findAll() { return stored == null ? List.of() : List.of(stored); }
        @Override public List<Order> findUnpaidOrders() { return findAll(); }
        @Override public Order findById(int orderId) {
            return stored != null && stored.getOrderId() == orderId ? stored : null;
        }
        @Override public void updateStatus(int orderId, OrderStatus status) {
            updatedStatus = status;
            stored.setOrderStatus(status);
        }
    }

    private static class FakePaymentStore implements OrderService.PaymentStore {
        Payment recorded;
        @Override public void recordPayment(Payment payment) { recorded = payment; }
    }

    private final FakeOrderStore orderStore = new FakeOrderStore();
    private final FakePaymentStore paymentStore = new FakePaymentStore();
    private final OrderService service = new OrderService(orderStore, paymentStore,
            () -> LocalDateTime.of(2026, 12, 18, 10, 30));
    private final User staff = new Staff(2, "Kasir", "kasir", "hash");
    private final Customer customer = new Customer(5, "Budi", "081234567890", "Mataram");
    private final ExpressWash express = new ExpressWash(3, "Cuci Express", PricingUnit.KG,
            new BigDecimal("12000"), new BigDecimal("3000"), 1);

    @Test void createOrderWithCorrectPrice() throws Exception {
        Order order = service.createOrder(staff, customer, express, new BigDecimal("2"), "  Pisahkan warna ");
        assertEquals("KCK-20261218-0001", order.getOrderCode());
        assertEquals(new BigDecimal("27000.00"), order.getTotalPrice());
        assertEquals(OrderStatus.RECEIVED, order.getOrderStatus());
        assertEquals("Pisahkan warna", order.getNotes());
        assertEquals(1, order.getDetails().size());
        OrderDetail detail = order.getDetails().get(0);
        assertEquals(order.getTotalPrice(), detail.getSubtotal());
        assertEquals(new BigDecimal("12000"), detail.getUnitPriceSnapshot());
        assertEquals(new BigDecimal("3000"), detail.getAdditionalFeeSnapshot());
    }

    @Test void rejectInvalidOrderQuantity() {
        assertThrows(ValidationException.class,
                () -> service.createOrder(staff, customer, express, BigDecimal.ZERO, null));
    }

    @Test void statusAndPaymentFlow() throws Exception {
        Order order = service.createOrder(staff, customer, express, BigDecimal.ONE, null);
        int orderId = order.getOrderId();

        assertThrows(InvalidOrderStatusException.class,
                () -> service.advanceStatus(orderId, OrderStatus.IRONING));

        service.advanceToNextStatus(orderId);
        assertEquals(OrderStatus.WASHING, orderStore.updatedStatus);
        service.advanceStatus(orderId, OrderStatus.IRONING);
        service.advanceStatus(orderId, OrderStatus.READY_FOR_PICKUP);

        assertThrows(InvalidOrderStatusException.class,
                () -> service.advanceStatus(orderId, OrderStatus.PICKED_UP));

        Payment payment = service.recordPayment(orderId, PaymentMethod.QRIS);
        assertEquals(order.getTotalPrice(), payment.getAmountPaid());
        assertEquals(payment, paymentStore.recorded);

        service.advanceStatus(orderId, OrderStatus.PICKED_UP);
        assertEquals(OrderStatus.PICKED_UP, order.getOrderStatus());
        assertThrows(InvalidOrderStatusException.class,
                () -> service.advanceToNextStatus(orderId));
    }
}