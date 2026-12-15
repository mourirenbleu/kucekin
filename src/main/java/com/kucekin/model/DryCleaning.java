package com.kucekin.model;

import java.math.BigDecimal;

public class DryCleaning extends LaundryService {
    public DryCleaning(int id, String name, PricingUnit unit, BigDecimal price, BigDecimal fee, int days) {
        super(id, name, unit, price, fee, days);
    }
    @Override public String getServiceType() { return "DRY_CLEANING"; }
    @Override public BigDecimal calculatePrice(BigDecimal quantity) { return basePrice(quantity); }
}
