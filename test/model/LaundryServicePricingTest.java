package model;

import exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LaundryServicePricingTest {
    private final RegularWash regular = new RegularWash(1, "Cuci Reguler", PricingUnit.KG,
            new BigDecimal("7000"), BigDecimal.ZERO, 3);
    private final ExpressWash express = new ExpressWash(2, "Cuci Express", PricingUnit.KG,
            new BigDecimal("12000"), new BigDecimal("3000"), 1);
    private final DryCleaning dryCleaning = new DryCleaning(3, "Dry Cleaning", PricingUnit.ITEM,
            new BigDecimal("25000"), BigDecimal.ZERO, 3);

    private void assertPrice(LaundryService service, String quantity, String expected) {
        assertEquals(new BigDecimal(expected), service.calculatePrice(new BigDecimal(quantity)));
    }

    @Test void regularPriceUsesActualQuantity() {
        assertPrice(regular, "1", "7000.00");
        assertPrice(regular, "1.5", "10500.00");
        assertPrice(regular, "2.2", "15400.00");
    }

    @Test void expressPriceIncludesConfiguredFee() {
        assertPrice(express, "1", "15000.00");
        assertPrice(express, "2", "27000.00");
        express.setAdditionalFee(BigDecimal.ZERO);
        assertPrice(express, "1", "12000.00");
    }

    @Test void dryCleaningUsesWholeItems() {
        assertPrice(dryCleaning, "1", "25000.00");
        assertPrice(dryCleaning, "2", "50000.00");
        assertThrows(ValidationException.class,
                () -> dryCleaning.calculatePrice(new BigDecimal("1.5")));
    }

    @Test void rejectInvalidQuantity() {
        assertThrows(ValidationException.class, () -> regular.calculatePrice(BigDecimal.ZERO));
        assertThrows(ValidationException.class, () -> express.calculatePrice(null));
        assertThrows(ValidationException.class, () -> dryCleaning.calculatePrice(new BigDecimal("-1")));
    }
}