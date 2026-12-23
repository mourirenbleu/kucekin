package service;

import exception.ValidationException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public final class OrderCodeGenerator {
    private OrderCodeGenerator() {}

    public static String format(LocalDate date, long sequence) {
        Objects.requireNonNull(date, "date");
        if (sequence < 1) throw new ValidationException("Nomor urut pesanan tidak valid.");
        return String.format("KCK-%s-%04d", date.format(DateTimeFormatter.BASIC_ISO_DATE), sequence);
    }
}