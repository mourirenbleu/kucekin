package com.kucekin.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStatusTest {
    @Test void nextWalksTheWholeLifecycle() {
        assertEquals(OrderStatus.WASHING, OrderStatus.RECEIVED.next());
        assertEquals(OrderStatus.IRONING, OrderStatus.WASHING.next());
        assertEquals(OrderStatus.READY_FOR_PICKUP, OrderStatus.IRONING.next());
        assertEquals(OrderStatus.PICKED_UP, OrderStatus.READY_FOR_PICKUP.next());
        assertNull(OrderStatus.PICKED_UP.next());
        assertTrue(OrderStatus.PICKED_UP.isTerminal());
    }

    @Test void onlyImmediateNextTransitionIsAllowed() {
        assertTrue(OrderStatus.RECEIVED.canMoveTo(OrderStatus.WASHING));
        assertFalse(OrderStatus.RECEIVED.canMoveTo(OrderStatus.RECEIVED));
        assertFalse(OrderStatus.RECEIVED.canMoveTo(OrderStatus.IRONING));
        assertFalse(OrderStatus.WASHING.canMoveTo(OrderStatus.RECEIVED));
        assertFalse(OrderStatus.PICKED_UP.canMoveTo(OrderStatus.RECEIVED));
        assertFalse(OrderStatus.RECEIVED.canMoveTo(null));
    }
}
