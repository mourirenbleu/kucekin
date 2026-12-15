package com.kucekin.model;

public enum PricingUnit {
    KG("Kg"), ITEM("Item");
    private final String label;
    PricingUnit(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override public String toString() { return label; }
}
