package model;

import exception.ValidationException;

import java.math.BigDecimal;
import java.util.Locale;

public enum ServiceType {
    REGULAR("Reguler"),
    EXPRESS("Express"),
    DRY_CLEANING("Dry Cleaning");

    private final String label;

    ServiceType(String label) { this.label = label; }

    public String getLabel() { return label; }

    public LaundryService create(int id, String name, PricingUnit unit,
                                 BigDecimal price, BigDecimal fee, int estimatedDays) {
        return switch (this) {
            case REGULAR -> new RegularWash(id, name, unit, price, fee, estimatedDays);
            case EXPRESS -> new ExpressWash(id, name, unit, price, fee, estimatedDays);
            case DRY_CLEANING -> new DryCleaning(id, name, unit, price, fee, estimatedDays);
        };
    }

    public static ServiceType fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            throw new ValidationException("Jenis layanan wajib diisi.");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT)
                .replace('-', '_').replace(' ', '_');
        return switch (normalized) {
            case "REGULAR", "REGULAR_WASH" -> REGULAR;
            case "EXPRESS", "EXPRESS_WASH" -> EXPRESS;
            case "DRY_CLEANING", "DRYCLEANING" -> DRY_CLEANING;
            default -> throw new ValidationException("Jenis layanan tidak dikenal: " + value);
        };
    }

    @Override public String toString() { return label; }
}