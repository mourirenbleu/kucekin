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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthServiceTest {
    private static class FakeUserStore implements AuthService.UserStore {
        final User admin = new Administrator(1, "Admin", "admin", "hash");
        final User staff = new Staff(2, "Kasir", "kasir", "hash");
        final List<User> users = List.of(admin, staff);
        String insertedUsername;
        int deactivatedId;
        int resetId;

        @Override public User login(String username, String password) {
            return "admin".equals(username) && "secret".equals(password) ? admin : null;
        }
        @Override public List<User> findAll() { return users; }
        @Override public void insert(String fullName, String username, String password, UserRole role) {
            insertedUsername = username;
        }
        @Override public void deactivate(int userId) { deactivatedId = userId; }
        @Override public void resetPassword(int userId, String newPassword) { resetId = userId; }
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
    }

    @Test void protectAdminAccount() throws Exception {
        service.resetStaffPassword(admin, 2, "newsecret");
        assertEquals(2, store.resetId);
        assertThrows(PermissionDeniedException.class,
                () -> service.resetStaffPassword(admin, 1, "newsecret"));
        assertThrows(PermissionDeniedException.class,
                () -> service.deactivateStaff(admin, 1));
        service.deactivateStaff(admin, 2);
        assertEquals(2, store.deactivatedId);
    }
}