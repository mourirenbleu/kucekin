package com.kucekin.model;

import java.math.BigDecimal;

/**
 * Express pricing: the variable price receives a 25% priority surcharge,
 * then the configured additional fee is added. No minimum quantity applies.
 */
public class ExpressWash extends LaundryService {
    static final BigDecimal PRIORITY_MULTIPLIER = new BigDecimal("1.25");

    public ExpressWash(int id, String name, PricingUnit unit, BigDecimal price, BigDecimal fee, int days) {
        super(id, name, unit, price, fee, days);
    }

    @Override public ServiceType getServiceType() { return ServiceType.EXPRESS; }

    @Override public BigDecimal calculatePrice(BigDecimal quantity) {
        BigDecimal validQuantity = requirePositiveQuantity(quantity);
        BigDecimal priorityPrice = getUnitPrice().multiply(validQuantity).multiply(PRIORITY_MULTIPLIER);
        return money(priorityPrice.add(getAdditionalFee()));
    }
}
