package com.kucekin.service;

import com.kucekin.exception.PermissionDeniedException;
import com.kucekin.model.Administrator;
import com.kucekin.model.Customer;
import com.kucekin.model.LaundryService;
import com.kucekin.model.PricingUnit;
import com.kucekin.model.RegularWash;
import com.kucekin.model.Staff;
import com.kucekin.model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CustomerAndCatalogServiceTest {
    @Test void customerDeleteRequiresPolymorphicPermission() throws Exception {
        int[] deleted = {0};
        CustomerService service = new CustomerService(new CustomerService.CustomerStore() {
            @Override public void insert(Customer customer) {}
            @Override public void update(Customer customer) {}
            @Override public void deleteById(int customerId) { deleted[0] = customerId; }
            @Override public Customer findById(int customerId) { return null; }
            @Override public List<Customer> findAll() { return List.of(); }
        });
        User staff = new Staff(2, "Kasir", "kasir", "hash");
        User admin = new Administrator(1, "Admin", "admin", "hash");
        assertThrows(PermissionDeniedException.class, () -> service.deactivateCustomer(staff, 5));
        service.deactivateCustomer(admin, 5);
        assertEquals(5, deleted[0]);
    }

    @Test void catalogueChangesRequireServicePermissionAndValidation() throws Exception {
        LaundryService[] inserted = {null};
        CatalogService service = new CatalogService(new CatalogService.ServiceStore() {
            @Override public void insert(LaundryService laundryService) { inserted[0] = laundryService; }
            @Override public void update(LaundryService laundryService) {}
            @Override public void setActive(int serviceId, boolean active) {}
            @Override public LaundryService findById(int serviceId) { return null; }
            @Override public List<LaundryService> findAll(boolean includeInactive) { return List.of(); }
        });
        RegularWash regular = new RegularWash(0, "Reguler", PricingUnit.KG,
                new BigDecimal("7000"), BigDecimal.ZERO, 3);
        assertThrows(PermissionDeniedException.class,
                () -> service.createService(new Staff(2, "Kasir", "kasir", "hash"), regular));
        service.createService(new Administrator(1, "Admin", "admin", "hash"), regular);
        assertEquals(regular, inserted[0]);
    }
}
