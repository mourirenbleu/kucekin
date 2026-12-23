package model;

import java.math.BigDecimal;

public class ExpressWash extends LaundryService {
    public ExpressWash(int id, String name, PricingUnit unit, BigDecimal price, BigDecimal fee, int days) {
        super(id, name, unit, price, fee, days);
    }

    @Override
    public ServiceType getServiceType() {
        return ServiceType.EXPRESS;
    }

    @Override
    public BigDecimal calculatePrice(BigDecimal quantity) {
        return calculateStandardPrice(quantity);
    }
}