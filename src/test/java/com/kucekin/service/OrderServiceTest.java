package com.kucekin.service;

import com.kucekin.exception.InvalidOrderStatusException;
import com.kucekin.exception.ValidationException;
import com.kucekin.model.Customer;
import com.kucekin.model.ExpressWash;
import com.kucekin.model.Order;
import com.kucekin.model.OrderDetail;
import com.kucekin.model.OrderStatus;
import com.kucekin.model.Payment;
import com.kucekin.model.PaymentMethod;
import com.kucekin.model.PaymentStatus;
import com.kucekin.model.PricingUnit;
import com.kucekin.model.Staff;
import com.kucekin.model.User;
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

    @Test void createOrderCalculatesExpressPriceAndReceivesSequentialCode() throws Exception {
        Order order = service.createOrder(staff, customer, express, new BigDecimal("2"), "  Pisahkan warna ");
        assertEquals("KCK-20261218-0001", order.getOrderCode());
        assertEquals(new BigDecimal("33000.00"), order.getTotalPrice());
        assertEquals(OrderStatus.RECEIVED, order.getOrderStatus());
        assertEquals("Pisahkan warna", order.getNotes());
        assertEquals(1, order.getDetails().size());
    }

    @Test void createOrderRejectsInvalidQuantity() {
        assertThrows(ValidationException.class,
                () -> service.createOrder(staff, customer, express, BigDecimal.ZERO, null));
    }

    @Test void statusMustAdvanceSequentiallyAndPickupRequiresPayment() throws Exception {
        Order order = service.createOrder(staff, customer, express, BigDecimal.ONE, null);
        assertThrows(InvalidOrderStatusException.class,
                () -> service.advanceStatus(order.getOrderId(), OrderStatus.IRONING));

        service.advanceToNextStatus(order.getOrderId());
        assertEquals(OrderStatus.WASHING, orderStore.updatedStatus);
        service.advanceStatus(order.getOrderId(), OrderStatus.IRONING);
        service.advanceStatus(order.getOrderId(), OrderStatus.READY_FOR_PICKUP);
        assertThrows(InvalidOrderStatusException.class,
                () -> service.advanceStatus(order.getOrderId(), OrderStatus.PICKED_UP));

        Payment payment = service.recordPayment(order.getOrderId(), PaymentMethod.QRIS);
        assertEquals(order.getTotalPrice(), payment.getAmountPaid());
        assertEquals(payment, paymentStore.recorded);

        service.advanceStatus(order.getOrderId(), OrderStatus.PICKED_UP);
        assertEquals(OrderStatus.PICKED_UP, order.getOrderStatus());
        assertThrows(InvalidOrderStatusException.class,
                () -> service.advanceToNextStatus(order.getOrderId()));
    }
}
