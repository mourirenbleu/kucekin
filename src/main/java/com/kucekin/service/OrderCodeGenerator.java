package com.kucekin.service;

import com.kucekin.exception.ValidationException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Formats the daily sequential order code, for example {@code KCK-20261218-0001}.
 * The sequence number itself is reserved atomically in the database by OrderDAO.
 */
public final class OrderCodeGenerator {
    private static final DateTimeFormatter DATE = DateTimeFormatter.BASIC_ISO_DATE;

    private OrderCodeGenerator() {}

    public static String format(LocalDate date, long sequence) {
        Objects.requireNonNull(date, "date");
        if (sequence < 1) throw new ValidationException("Nomor urut pesanan tidak valid.");
        return "KCK-" + date.format(DATE) + "-" + String.format("%04d", sequence);
    }
}
