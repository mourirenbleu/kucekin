package com.kucekin.model;

public enum OrderStatus {
    RECEIVED("Antrean"), WASHING("Dicuci"), IRONING("Disetrika"),
    READY_FOR_PICKUP("Siap Diambil"), PICKED_UP("Sudah Diambil");
    private final String label;
    OrderStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
