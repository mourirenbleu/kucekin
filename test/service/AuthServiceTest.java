package service;

import exception.AuthenticationException;
import exception.PermissionDeniedException;
import exception.ValidationException;
import model.Administrator;
import model.Staff;
import model.User;
import model.UserRole;
import org.junit.jupiter.api.Test;

import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {
    private static class FakeUserStore implements AuthService.UserStore {
        final User admin = new Administrator(1, "Admin", "admin", PasswordUtil.hash("secret"));
        final User staff = new Staff(2, "Kasir", "kasir", PasswordUtil.hash("kasir123"));
        boolean staffActive = true;
        String insertedUsername;
        int resetId;

        @Override public User login(String username, String password) {
            for (User user : findAll()) {
                if (user.getUsername().equals(username)
                        && user.getPasswordHash().equals(PasswordUtil.hash(password))) {
                    return user;
                }
            }
            return null;
        }
        @Override public List<User> findAll() {
            return staffActive ? List.of(admin, staff) : List.of(admin);
        }
        @Override public List<User> findInactive() {
            return staffActive ? List.of() : List.of(staff);
        }
        @Override public void insert(String fullName, String username, String password, UserRole role) {
            insertedUsername = username;
        }
        @Override public void deactivate(int userId) { staffActive = false; }
        @Override public void activate(int userId) { staffActive = true; }
        @Override public void resetPassword(int userId, String newPassword) {
            resetId = userId;
            staff.setPasswordHash(PasswordUtil.hash(newPassword));
        }
    }

    private final FakeUserStore store = new FakeUserStore();
    private final AuthService service = new AuthService(store);
    private final User admin = store.admin;
    private final User staff = store.staff;

    @Test void testLogin() throws Exception {
        assertEquals(admin, service.login(" admin ", "secret"));
        assertThrows(AuthenticationException.class, () -> service.login("admin", "wrong"));
        assertThrows(ValidationException.class, () -> service.login(" ", "secret"));
    }

    @Test void testUserManagementPermission() throws Exception {
        service.createStaff(admin, "Kasir Baru", "kasir2", "secret1");
        assertEquals("kasir2", store.insertedUsername);
        assertThrows(PermissionDeniedException.class,
                () -> service.createStaff(staff, "X", "xuser", "secret1"));
        assertThrows(PermissionDeniedException.class, () -> service.listUsers(staff));
        assertThrows(PermissionDeniedException.class, () -> service.listInactiveUsers(staff));
        assertThrows(PermissionDeniedException.class, () -> service.reactivateStaff(staff, 2));
    }

    @Test void protectAdminAccount() {
        assertThrows(PermissionDeniedException.class,
                () -> service.resetStaffPassword(admin, 1, "secret", "newsecret"));
        assertThrows(PermissionDeniedException.class, () -> service.deactivateStaff(admin, 1));
    }

    @Test void resetRequiresAdminPasswordAndDifferentStaffPassword() throws Exception {
        assertThrows(AuthenticationException.class,
                () -> service.resetStaffPassword(admin, 2, "wrong", "newsecret"));
        assertThrows(ValidationException.class,
                () -> service.resetStaffPassword(admin, 2, "secret", "kasir123"));
        assertThrows(ValidationException.class,
                () -> service.resetStaffPassword(admin, 2, "secret", "short"));
        assertThrows(ValidationException.class,
                () -> service.resetStaffPassword(admin, 2, "secret", "      "));
        assertEquals(0, store.resetId);
        service.verifyAdminPassword(admin, "secret");
        service.resetStaffPassword(admin, 2, "secret", "newsecret");
        assertEquals(2, store.resetId);
        assertEquals(staff, service.login("kasir", "newsecret"));
        assertThrows(AuthenticationException.class, () -> service.login("kasir", "kasir123"));
    }

    @Test void inactiveStaffCanBeReactivated() throws Exception {
        service.deactivateStaff(admin, 2);
        assertEquals(List.of(admin), service.listUsers(admin));
        assertEquals(List.of(staff), service.listInactiveUsers(admin));
        assertThrows(AuthenticationException.class, () -> service.login("kasir", "kasir123"));
        assertThrows(ValidationException.class,
                () -> service.resetStaffPassword(admin, 2, "secret", "newsecret"));
        service.reactivateStaff(admin, 2);
        assertEquals(List.of(admin, staff), service.listUsers(admin));
        assertTrue(service.listInactiveUsers(admin).isEmpty());
        assertEquals(staff, service.login("kasir", "kasir123"));
    }
}