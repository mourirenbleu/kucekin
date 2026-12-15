package com.kucekin.model;

import java.math.BigDecimal;

public class ExpressWash extends LaundryService {
    public ExpressWash(int id, String name, PricingUnit unit, BigDecimal price, BigDecimal fee, int days) {
        super(id, name, unit, price, fee, days);
    }
    @Override public String getServiceType() { return "EXPRESS"; }
    @Override public BigDecimal calculatePrice(BigDecimal quantity) { return basePrice(quantity); }
}
