package com.kucekin.model;

public enum PaymentStatus {
    UNPAID("Belum Lunas"), PAID("Lunas");
    private final String label;
    PaymentStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
