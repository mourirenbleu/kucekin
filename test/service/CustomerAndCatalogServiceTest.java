package service;

import exception.PermissionDeniedException;
import model.Administrator;
import model.Customer;
import model.LaundryService;
import model.PricingUnit;
import model.RegularWash;
import model.Staff;
import model.User;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CustomerAndCatalogServiceTest {
    @Test void testCustomerDeactivationPermission() throws Exception {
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
        assertThrows(PermissionDeniedException.class, () -> service.deactivateCustomer(null, 5));
        assertEquals(0, deleted[0]);
        
        service.deactivateCustomer(staff, 5);
        assertEquals(5, deleted[0]);
        service.deactivateCustomer(admin, 6);
        assertEquals(6, deleted[0]);
    }

    @Test void testCatalogPermission() throws Exception {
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