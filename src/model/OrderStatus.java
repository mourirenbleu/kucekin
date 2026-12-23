package model;

public enum OrderStatus {
    RECEIVED("Antrean"),
    WASHING("Dicuci"),
    IRONING("Disetrika"),
    READY_FOR_PICKUP("Siap Diambil"),
    PICKED_UP("Sudah Diambil");

    private final String label;

    OrderStatus(String label) { this.label = label; }

    public String getLabel() { return label; }

    public OrderStatus next() {
        return switch (this) {
            case RECEIVED -> WASHING;
            case WASHING -> IRONING;
            case IRONING -> READY_FOR_PICKUP;
            case READY_FOR_PICKUP -> PICKED_UP;
            case PICKED_UP -> null;
        };
    }

    public boolean canMoveTo(OrderStatus target) {
        return target != null && target == next();
    }

    public boolean isTerminal() { return this == PICKED_UP; }

    @Override public String toString() { return label; }
}