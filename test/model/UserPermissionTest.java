package model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserPermissionTest {
    @Test void adminCanOnlyViewCustomers() {
        User admin = new Administrator(1, "Admin", "admin", "hash");
        assertTrue(admin.canManageUsers());
        assertTrue(admin.canViewReports());
        assertFalse(admin.canManageCustomers());
        assertFalse(admin.canDeleteCustomer());
        assertTrue(admin.canManageServices());
    }

    @Test void staffHasCustomerPermissions() {
        User staff = new Staff(2, "Kasir", "kasir", "hash");
        assertFalse(staff.canManageUsers());
        assertFalse(staff.canViewReports());
        assertTrue(staff.canManageCustomers());
        assertTrue(staff.canDeleteCustomer());
        assertFalse(staff.canManageServices());
    }
}