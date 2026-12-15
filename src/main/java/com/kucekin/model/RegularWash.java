package com.kucekin.model;

import java.math.BigDecimal;

public class RegularWash extends LaundryService {
    public RegularWash(int id, String name, PricingUnit unit, BigDecimal price, BigDecimal fee, int days) {
        super(id, name, unit, price, fee, days);
    }
    @Override public String getServiceType() { return "REGULAR"; }
    @Override public BigDecimal calculatePrice(BigDecimal quantity) { return basePrice(quantity); }
}
