package com.kucekin.model;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Regular pricing: quantity is rounded up to the next 0.5 unit and a minimum
 * of 2 billable units applies, then the configured additional fee is added.
 */
public class RegularWash extends LaundryService {
    static final BigDecimal MINIMUM_BILLABLE_QUANTITY = new BigDecimal("2");
    private static final BigDecimal ROUNDING_STEP = new BigDecimal("0.5");

    public RegularWash(int id, String name, PricingUnit unit, BigDecimal price, BigDecimal fee, int days) {
        super(id, name, unit, price, fee, days);
    }

    @Override public ServiceType getServiceType() { return ServiceType.REGULAR; }

    @Override public BigDecimal calculatePrice(BigDecimal quantity) {
        BigDecimal validQuantity = requirePositiveQuantity(quantity);
        BigDecimal rounded = validQuantity.divide(ROUNDING_STEP, 0, RoundingMode.CEILING)
                .multiply(ROUNDING_STEP);
        BigDecimal billable = rounded.max(MINIMUM_BILLABLE_QUANTITY);
        return money(getUnitPrice().multiply(billable).add(getAdditionalFee()));
    }
}
