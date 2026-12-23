package model;

import exception.ValidationException;

import java.math.BigDecimal;
import java.math.RoundingMode;

public abstract class LaundryService {
    private int serviceId;
    private String serviceName;
    private PricingUnit pricingUnit;
    private BigDecimal unitPrice;
    private BigDecimal additionalFee;
    private int estimatedDays;
    private boolean active = true;

    protected LaundryService(int serviceId, String serviceName, PricingUnit pricingUnit,
                             BigDecimal unitPrice, BigDecimal additionalFee, int estimatedDays) {
        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.pricingUnit = pricingUnit;
        this.unitPrice = unitPrice;
        this.additionalFee = additionalFee;
        this.estimatedDays = estimatedDays;
    }

    public abstract ServiceType getServiceType();
    public abstract BigDecimal calculatePrice(BigDecimal quantity);

    protected final BigDecimal calculateStandardPrice(BigDecimal quantity) {
        if (quantity == null || quantity.signum() <= 0) {
            throw new ValidationException("Jumlah harus lebih dari 0.");
        }
        if (pricingUnit == PricingUnit.ITEM && quantity.stripTrailingZeros().scale() > 0) {
            throw new ValidationException("Jumlah layanan per item harus berupa bilangan bulat.");
        }

        BigDecimal total = unitPrice.multiply(quantity).add(additionalFee);
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    public int getServiceId() { return serviceId; }
    public void setServiceId(int serviceId) { this.serviceId = serviceId; }
    public String getServiceName() { return serviceName; }
    public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    public PricingUnit getPricingUnit() { return pricingUnit; }
    public void setPricingUnit(PricingUnit pricingUnit) { this.pricingUnit = pricingUnit; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    public BigDecimal getAdditionalFee() { return additionalFee; }
    public void setAdditionalFee(BigDecimal additionalFee) { this.additionalFee = additionalFee; }
    public int getEstimatedDays() { return estimatedDays; }
    public void setEstimatedDays(int estimatedDays) { this.estimatedDays = estimatedDays; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override public String toString() {
        String price = "Rp " + unitPrice.stripTrailingZeros().toPlainString()
                + "/" + pricingUnit.getLabel();
        if (additionalFee.signum() > 0) {
            price += " + Rp " + additionalFee.stripTrailingZeros().toPlainString();
        }
        return serviceName + " (" + price + ")";
    }
}