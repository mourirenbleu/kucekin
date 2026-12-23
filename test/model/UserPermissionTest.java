package model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserPermissionTest {
    @Test void adminHasAllPermissions() {
        User admin = new Administrator(1, "Admin", "admin", "hash");
        assertTrue(admin.canManageUsers());
        assertTrue(admin.canViewReports());
        assertTrue(admin.canDeleteCustomer());
        assertTrue(admin.canManageServices());
    }

    @Test void staffHasLimitedPermissions() {
        User staff = new Staff(2, "Kasir", "kasir", "hash");
        assertFalse(staff.canManageUsers());
        assertFalse(staff.canViewReports());
        assertTrue(staff.canDeleteCustomer());
        assertFalse(staff.canManageServices());
    }
}