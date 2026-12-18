package com.kucekin.service;

import com.kucekin.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderCodeGeneratorTest {
    @Test void formatIsDailyAndZeroPadded() {
        assertEquals("KCK-20261218-0001", OrderCodeGenerator.format(LocalDate.of(2026, 12, 18), 1));
        assertEquals("KCK-20261218-0042", OrderCodeGenerator.format(LocalDate.of(2026, 12, 18), 42));
        assertEquals("KCK-20261219-10000", OrderCodeGenerator.format(LocalDate.of(2026, 12, 19), 10000));
    }

    @Test void invalidSequenceIsRejected() {
        assertThrows(ValidationException.class,
                () -> OrderCodeGenerator.format(LocalDate.of(2026, 12, 18), 0));
    }
}
