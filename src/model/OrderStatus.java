package model;

public enum OrderStatus {
    RECEIVED("Antrean"), WASHING("Dicuci"), IRONING("Disetrika"),
    READY_FOR_PICKUP("Siap Diambil"), PICKED_UP("Sudah Diambil");

    private final String label;

    OrderStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    public OrderStatus next() {
        int nextOrdinal = ordinal() + 1;
        return nextOrdinal < values().length ? values()[nextOrdinal] : null;
    }

    public boolean canMoveTo(OrderStatus target) {
        return target != null && target == next();
    }

    public boolean isTerminal() { return next() == null; }

    @Override public String toString() { return label; }
}
