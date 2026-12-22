package model;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class DryCleaning extends LaundryService {
    static final BigDecimal DELICATE_HANDLING_RATE = new BigDecimal("0.10");

    public DryCleaning(int id, String name, PricingUnit unit, BigDecimal price, BigDecimal fee, int days) {
        super(id, name, unit, price, fee, days);
    }

    @Override public ServiceType getServiceType() { return ServiceType.DRY_CLEANING; }

    @Override public BigDecimal calculatePrice(BigDecimal quantity) {
        BigDecimal validQuantity = requirePositiveQuantity(quantity);
        BigDecimal wholeItems = validQuantity.setScale(0, RoundingMode.CEILING);
        BigDecimal itemSubtotal = getUnitPrice().multiply(wholeItems);
        BigDecimal handling = itemSubtotal.multiply(DELICATE_HANDLING_RATE);
        return money(itemSubtotal.add(handling).add(getAdditionalFee()));
    }
}
