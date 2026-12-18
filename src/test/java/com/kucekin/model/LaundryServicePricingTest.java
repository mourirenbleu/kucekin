package com.kucekin.model;

import com.kucekin.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LaundryServicePricingTest {
    private static final BigDecimal PRICE = new BigDecimal("10000");
    private static final BigDecimal FEE = new BigDecimal("1000");

    private RegularWash regular() {
        return new RegularWash(1, "Reguler", PricingUnit.KG, PRICE, FEE, 3);
    }
    private ExpressWash express() {
        return new ExpressWash(2, "Express", PricingUnit.KG, PRICE, FEE, 1);
    }
    private DryCleaning dryCleaning() {
        return new DryCleaning(3, "Dry Cleaning", PricingUnit.ITEM, PRICE, FEE, 3);
    }

    @Test void regularAppliesMinimumAndHalfUnitRounding() {
        assertEquals(new BigDecimal("21000.00"), regular().calculatePrice(new BigDecimal("1")));
        assertEquals(new BigDecimal("26000.00"), regular().calculatePrice(new BigDecimal("2.2")));
        assertEquals(new BigDecimal("26000.00"), regular().calculatePrice(new BigDecimal("2.5")));
    }

    @Test void expressAppliesPrioritySurchargeWithoutMinimum() {
        assertEquals(new BigDecimal("13500.00"), express().calculatePrice(BigDecimal.ONE));
        assertEquals(new BigDecimal("28500.00"), express().calculatePrice(new BigDecimal("2.2")));
    }

    @Test void dryCleaningBillsWholeItemsPlusHandling() {
        assertEquals(new BigDecimal("12000.00"), dryCleaning().calculatePrice(BigDecimal.ONE));
        assertEquals(new BigDecimal("34000.00"), dryCleaning().calculatePrice(new BigDecimal("2.2")));
    }

    @Test void sameInputsProduceGenuinelyDifferentPolymorphicPrices() {
        BigDecimal quantity = new BigDecimal("2.2");
        assertNotEquals(regular().calculatePrice(quantity), express().calculatePrice(quantity));
        assertNotEquals(express().calculatePrice(quantity), dryCleaning().calculatePrice(quantity));
        assertNotEquals(regular().calculatePrice(quantity), dryCleaning().calculatePrice(quantity));
    }

    @Test void nonPositiveQuantityIsRejected() {
        assertThrows(ValidationException.class, () -> regular().calculatePrice(BigDecimal.ZERO));
        assertThrows(ValidationException.class, () -> express().calculatePrice(null));
    }
}
