package service;

import exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderCodeGeneratorTest {
    @Test void formatOrderCode() {
        LocalDate date = LocalDate.of(2026, 12, 18);
        assertEquals("KCK-20261218-0001", OrderCodeGenerator.format(date, 1));
        assertEquals("KCK-20261218-0042", OrderCodeGenerator.format(date, 42));
        assertEquals("KCK-20261219-10000", OrderCodeGenerator.format(date.plusDays(1), 10000));
    }

    @Test void rejectInvalidSequence() {
        assertThrows(ValidationException.class,
                () -> OrderCodeGenerator.format(LocalDate.of(2026, 12, 18), 0));
    }
}