package com.kucekin.model;

public enum PaymentMethod {
    CASH("Tunai"), TRANSFER("Transfer"), QRIS("QRIS");
    private final String label;
    PaymentMethod(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
