package model;

import java.math.BigDecimal;

public class DryCleaning extends LaundryService {
    public DryCleaning(int id, String name, PricingUnit unit, BigDecimal price, BigDecimal fee, int days) {
        super(id, name, unit, price, fee, days);
    }

    @Override
    public ServiceType getServiceType() {
        return ServiceType.DRY_CLEANING;
    }

    @Override
    public BigDecimal calculatePrice(BigDecimal quantity) {
        return calculateStandardPrice(quantity);
    }
}