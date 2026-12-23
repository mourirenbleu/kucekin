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

import static org.junit.jupiter.api.Assertions.*;

class CustomerAndCatalogServiceTest {
    private final User staff = new Staff(2, "Kasir", "kasir", "hash");
    private final User admin = new Administrator(1, "Admin", "admin", "hash");

    @Test void adminReadOnlyAndCashierCanManageCustomer() throws Exception {
        Customer customer = new Customer(5, "Budi", "081234567890", "Mataram");
        int[] changes = {0};
        CustomerService service = new CustomerService(new CustomerService.CustomerStore() {
            @Override public void insert(Customer c) { changes[0]++; }
            @Override public void update(Customer c) { changes[0]++; }
            @Override public void deleteById(int id) { setActive(id, false); }
            @Override public void setActive(int id, boolean active) {
                customer.setActive(active);
                changes[0]++;
            }
            @Override public Customer findById(int id) { return customer; }
            @Override public List<Customer> findAll() {
                return customer.isActive() ? List.of(customer) : List.of();
            }
            @Override public List<Customer> findInactive() {
                return customer.isActive() ? List.of() : List.of(customer);
            }
        });
        assertEquals(List.of(customer), service.listCustomers());
        assertThrows(PermissionDeniedException.class, () -> service.createCustomer(admin, customer));
        assertThrows(PermissionDeniedException.class, () -> service.updateCustomer(admin, customer));
        assertThrows(PermissionDeniedException.class, () -> service.deactivateCustomer(admin, 5));
        assertThrows(PermissionDeniedException.class, () -> service.reactivateCustomer(admin, 5));
        assertThrows(PermissionDeniedException.class, () -> service.deactivateCustomer(null, 5));
        assertEquals(0, changes[0]);

        service.createCustomer(staff, customer);
        service.updateCustomer(staff, customer);
        service.deactivateCustomer(staff, 5);
        assertFalse(customer.isActive());
        assertEquals(List.of(customer), service.listInactiveCustomers());
        service.reactivateCustomer(staff, 5);
        assertTrue(customer.isActive());
        assertEquals(4, changes[0]);
    }

    @Test void catalogPermissionAndArchive() throws Exception {
        RegularWash regular = new RegularWash(1, "Reguler", PricingUnit.KG,
                new BigDecimal("7000"), BigDecimal.ZERO, 3);
        LaundryService[] inserted = {null};
        CatalogService service = new CatalogService(new CatalogService.ServiceStore() {
            @Override public void insert(LaundryService laundryService) { inserted[0] = laundryService; }
            @Override public void update(LaundryService laundryService) {}
            @Override public void setActive(int id, boolean active) { regular.setActive(active); }
            @Override public LaundryService findById(int id) { return regular; }
            @Override public List<LaundryService> findAll(boolean includeInactive) {
                return includeInactive || regular.isActive() ? List.of(regular) : List.of();
            }
        });
        assertThrows(PermissionDeniedException.class, () -> service.createService(staff, regular));
        assertThrows(PermissionDeniedException.class, () -> service.setServiceActive(staff, 1, false));
        service.createService(admin, regular);
        assertEquals(regular, inserted[0]);
        assertEquals(List.of(regular), service.listServices(false));
        service.setServiceActive(admin, 1, false);
        assertTrue(service.listServices(false).isEmpty());
        assertEquals(List.of(regular), service.listInactiveServices());
        service.setServiceActive(admin, 1, true);
        assertTrue(service.listInactiveServices().isEmpty());
        assertEquals(List.of(regular), service.listServices(false));
    }
}