package com.kucekin.service;

import com.kucekin.exception.ValidationException;
import com.kucekin.model.Customer;
import com.kucekin.model.PricingUnit;
import com.kucekin.model.RegularWash;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class InputValidatorTest {
    @Test void customerIsNormalizedAndPhoneChecked() {
        Customer customer = InputValidator.validateCustomer(
                new Customer(0, "  Budi  ", " +62 812-3456-7890 ", "  Mataram "));
        assertEquals("Budi", customer.getCustomerName());
        assertEquals("+62 812-3456-7890", customer.getPhoneNumber());
        assertEquals("Mataram", customer.getAddress());

        assertThrows(ValidationException.class, () -> InputValidator.validateCustomer(
                new Customer(0, "Budi", "123", null)));
        assertThrows(ValidationException.class, () -> InputValidator.validateCustomer(
                new Customer(0, " ", "081234567890", null)));
    }

    @Test void serviceRulesAreCentralized() {
        RegularWash service = new RegularWash(0, " Reguler ", PricingUnit.KG,
                new BigDecimal("7000"), BigDecimal.ZERO, 3);
        assertEquals("Reguler", InputValidator.validateService(service).getServiceName());

        RegularWash negative = new RegularWash(0, "Reguler", PricingUnit.KG,
                new BigDecimal("-1"), BigDecimal.ZERO, 3);
        assertThrows(ValidationException.class, () -> InputValidator.validateService(negative));
    }

    @Test void quantityParsingSupportsIndonesianDecimalCommaAndItemRule() {
        assertEquals(new BigDecimal("1.5"), InputValidator.parseQuantity("1,5"));
        assertThrows(ValidationException.class, () -> InputValidator.parseQuantity("abc"));

        RegularWash itemService = new RegularWash(1, "Item", PricingUnit.ITEM,
                new BigDecimal("1000"), BigDecimal.ZERO, 1);
        assertThrows(ValidationException.class,
                () -> InputValidator.validateQuantity(new BigDecimal("1.5"), itemService));
    }

    @Test void loginAndReportPeriodValidation() {
        assertEquals("admin", InputValidator.validateLogin(" admin ", "secret"));
        assertThrows(ValidationException.class, () -> InputValidator.validateLogin("admin", " "));
        assertThrows(ValidationException.class,
                () -> InputValidator.parseReportPeriod("2026-12-18", "2026-12-17"));
        assertThrows(ValidationException.class,
                () -> InputValidator.parseReportPeriod("18-12-2026", "2026-12-19"));
        assertNull(InputValidator.optionalText(" ", "Catatan", 500));
    }
}
