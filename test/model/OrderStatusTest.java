package model;

import org.junit.jupiter.api.Test;

import static model.OrderStatus.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStatusTest {
    @Test void statusAdvancesInOrder() {
        assertEquals(WASHING, RECEIVED.next());
        assertEquals(IRONING, WASHING.next());
        assertEquals(READY_FOR_PICKUP, IRONING.next());
        assertEquals(PICKED_UP, READY_FOR_PICKUP.next());
        assertNull(PICKED_UP.next());
        assertTrue(PICKED_UP.isTerminal());
    }

    @Test void rejectInvalidTransitions() {
        assertTrue(RECEIVED.canMoveTo(WASHING));
        assertFalse(RECEIVED.canMoveTo(RECEIVED));
        assertFalse(RECEIVED.canMoveTo(IRONING));
        assertFalse(WASHING.canMoveTo(RECEIVED));
        assertFalse(PICKED_UP.canMoveTo(RECEIVED));
        assertFalse(RECEIVED.canMoveTo(null));
    }
}