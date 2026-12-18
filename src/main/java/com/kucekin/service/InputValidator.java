package com.kucekin.service;

import com.kucekin.exception.ValidationException;
import com.kucekin.model.Customer;
import com.kucekin.model.LaundryService;
import com.kucekin.model.PaymentMethod;
import com.kucekin.model.PricingUnit;
import com.kucekin.model.User;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * The single home for input rules. Swing panels collect raw values and call
 * these methods (usually through a service) instead of duplicating checks.
 */
public final class InputValidator {
    private static final Pattern PHONE = Pattern.compile("^[+0-9][0-9\\s\\-()]{7,29}$");
    private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9._-]{3,60}$");
    private static final BigDecimal MAX_QUANTITY = new BigDecimal("1000");

    private InputValidator() {}

    public record ReportPeriod(LocalDate start, LocalDate end) {}

    public static String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " wajib diisi.");
        }
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new ValidationException(field + " maksimal " + maxLength + " karakter.");
        }
        return normalized;
    }

    public static String optionalText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) return null;
        String normalized = value.trim();
        if (normalized.length() > maxLength) {
            throw new ValidationException(field + " maksimal " + maxLength + " karakter.");
        }
        return normalized;
    }

    public static void requirePositiveId(int id, String field) {
        if (id <= 0) throw new ValidationException(field + " tidak valid.");
    }

    public static Customer validateCustomer(Customer customer) {
        if (customer == null) throw new ValidationException("Data pelanggan wajib diisi.");
        String name = requireText(customer.getCustomerName(), "Nama pelanggan", 120);
        String phone = requireText(customer.getPhoneNumber(), "Nomor telepon", 30);
        long digits = phone.chars().filter(Character::isDigit).count();
        if (!PHONE.matcher(phone).matches() || digits < 8 || digits > 15) {
            throw new ValidationException("Nomor telepon tidak valid.");
        }
        customer.setCustomerName(name);
        customer.setPhoneNumber(phone);
        customer.setAddress(optionalText(customer.getAddress(), "Alamat", 255));
        return customer;
    }

    public static LaundryService validateService(LaundryService service) {
        if (service == null) throw new ValidationException("Data layanan wajib diisi.");
        service.setServiceName(requireText(service.getServiceName(), "Nama layanan", 120));
        if (service.getServiceType() == null) throw new ValidationException("Jenis layanan wajib dipilih.");
        if (service.getPricingUnit() == null) throw new ValidationException("Satuan harga wajib dipilih.");
        if (service.getUnitPrice() == null || service.getUnitPrice().signum() < 0) {
            throw new ValidationException("Harga per satuan tidak boleh negatif.");
        }
        if (service.getAdditionalFee() == null || service.getAdditionalFee().signum() < 0) {
            throw new ValidationException("Biaya tambahan tidak boleh negatif.");
        }
        if (service.getEstimatedDays() < 1 || service.getEstimatedDays() > 30) {
            throw new ValidationException("Estimasi pengerjaan harus antara 1 dan 30 hari.");
        }
        return service;
    }

    /** Returns the normalized username; passwords are intentionally not trimmed. */
    public static String validateLogin(String username, String password) {
        String normalized = requireText(username, "Username", 60);
        if (password == null || password.isBlank()) {
            throw new ValidationException("Username dan password wajib diisi.");
        }
        return normalized;
    }

    public static void validateNewUser(String fullName, String username, String password) {
        requireText(fullName, "Nama lengkap", 120);
        String normalizedUsername = requireText(username, "Username", 60);
        if (!USERNAME.matcher(normalizedUsername).matches()) {
            throw new ValidationException("Username hanya boleh berisi huruf, angka, titik, garis bawah, atau tanda hubung.");
        }
        validatePassword(password);
    }

    public static void validatePassword(String password) {
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password minimal 6 karakter.");
        }
    }

    public static BigDecimal parseQuantity(String text) {
        String normalized = requireText(text, "Jumlah", 30).replace(" ", "");
        if (normalized.contains(",") && !normalized.contains(".")) {
            normalized = normalized.replace(',', '.');
        }
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException e) {
            throw new ValidationException("Jumlah harus berupa angka yang valid.");
        }
    }

    public static BigDecimal validateQuantity(BigDecimal quantity, LaundryService service) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Jumlah harus lebih dari 0.");
        }
        if (quantity.compareTo(MAX_QUANTITY) > 0) {
            throw new ValidationException("Jumlah maksimal " + MAX_QUANTITY.toPlainString() + ".");
        }
        if (service != null && service.getPricingUnit() == PricingUnit.ITEM
                && quantity.stripTrailingZeros().scale() > 0) {
            throw new ValidationException("Jumlah layanan per item harus berupa bilangan bulat.");
        }
        return quantity;
    }

    public static String validateOrder(User actor, Customer customer, LaundryService service,
                                       BigDecimal quantity, String notes) {
        if (actor == null) throw new ValidationException("Pengguna harus login terlebih dahulu.");
        if (customer == null || customer.getCustomerId() <= 0) {
            throw new ValidationException("Tambahkan data pelanggan terlebih dahulu.");
        }
        if (service == null || service.getServiceId() <= 0) {
            throw new ValidationException("Tambahkan data layanan terlebih dahulu.");
        }
        if (!service.isActive()) throw new ValidationException("Layanan yang dipilih sedang nonaktif.");
        validateQuantity(quantity, service);
        return optionalText(notes, "Catatan", 500);
    }

    public static void validatePayment(int orderId, BigDecimal amount, PaymentMethod method) {
        requirePositiveId(orderId, "Pesanan");
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Nominal pembayaran harus lebih dari 0.");
        }
        if (method == null) throw new ValidationException("Metode pembayaran wajib dipilih.");
    }

    public static ReportPeriod parseReportPeriod(String startText, String endText) {
        try {
            LocalDate start = LocalDate.parse(requireText(startText, "Tanggal mulai", 10));
            LocalDate end = LocalDate.parse(requireText(endText, "Tanggal akhir", 10));
            if (end.isBefore(start)) {
                throw new ValidationException("Tanggal akhir tidak boleh lebih awal dari tanggal mulai.");
            }
            return new ReportPeriod(start, end);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Format tanggal harus YYYY-MM-DD.");
        }
    }
}
