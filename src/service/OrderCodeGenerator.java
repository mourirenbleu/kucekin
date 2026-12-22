package service;

import exception.ValidationException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class OrderCodeGenerator {
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private OrderCodeGenerator() {}

    public static String format(LocalDate date, long sequence) {
        Objects.requireNonNull(date, "date");
        if (sequence < 1) throw new ValidationException("Nomor urut pesanan tidak valid.");
        return "KCK-" + date.format(DATE) + "-" + String.format("%04d", sequence);
    }
}
