package com.kucekin.model;

import com.kucekin.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ServiceTypeTest {
    @Test void databaseValuesMapToEnumAndImplementation() {
        assertEquals(ServiceType.REGULAR, ServiceType.fromDatabase("REGULAR"));
        assertEquals(ServiceType.EXPRESS, ServiceType.fromDatabase(" express "));
        assertEquals(ServiceType.DRY_CLEANING, ServiceType.fromDatabase("dry-cleaning"));

        LaundryService service = ServiceType.EXPRESS.create(7, "Express", PricingUnit.KG,
                new BigDecimal("12000"), BigDecimal.ZERO, 1);
        assertInstanceOf(ExpressWash.class, service);
        assertEquals(ServiceType.EXPRESS, service.getServiceType());
    }

    @Test void unknownDatabaseValueIsRejectedInsteadOfSilentlyBecomingRegular() {
        assertThrows(ValidationException.class, () -> ServiceType.fromDatabase("UNKNOWN"));
        assertThrows(ValidationException.class, () -> ServiceType.fromDatabase(" "));
    }
}
