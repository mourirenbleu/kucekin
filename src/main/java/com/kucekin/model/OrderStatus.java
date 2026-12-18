package com.kucekin.model;

/** Sequential laundry order lifecycle. {@link #PICKED_UP} is terminal. */
public enum OrderStatus {
    RECEIVED("Antrean"), WASHING("Dicuci"), IRONING("Disetrika"),
    READY_FOR_PICKUP("Siap Diambil"), PICKED_UP("Sudah Diambil");

    private final String label;

    OrderStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    /** Returns the only permitted next status, or {@code null} when terminal. */
    public OrderStatus next() {
        int nextOrdinal = ordinal() + 1;
        return nextOrdinal < values().length ? values()[nextOrdinal] : null;
    }

    /** A transition is valid only to the immediate next lifecycle stage. */
    public boolean canMoveTo(OrderStatus target) {
        return target != null && target == next();
    }

    public boolean isTerminal() { return next() == null; }

    @Override public String toString() { return label; }
}
