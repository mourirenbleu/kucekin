package com.kucekin.service;

import com.kucekin.exception.AuthenticationException;
import com.kucekin.exception.PermissionDeniedException;
import com.kucekin.exception.ValidationException;
import com.kucekin.model.Administrator;
import com.kucekin.model.Staff;
import com.kucekin.model.User;
import com.kucekin.model.UserRole;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthServiceTest {
    private static class FakeUserStore implements AuthService.UserStore {
        final List<User> users = new ArrayList<>(List.of(
                new Administrator(1, "Admin", "admin", "hash"),
                new Staff(2, "Kasir", "kasir", "hash")));
        String insertedUsername;
        int deactivatedId;
        int resetId;

        @Override public User login(String username, String password) {
            return "admin".equals(username) && "secret".equals(password) ? users.get(0) : null;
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
    private final User admin = store.users.get(0);
    private final User staff = store.users.get(1);

    @Test void loginSucceedsAndFailsWithCustomException() throws Exception {
        assertEquals(admin, service.login(" admin ", "secret"));
        assertThrows(AuthenticationException.class, () -> service.login("admin", "wrong"));
        assertThrows(ValidationException.class, () -> service.login(" ", "secret"));
    }

    @Test void onlyAdministratorCanManageUsers() throws Exception {
        service.createStaff(admin, "Kasir Baru", "kasir2", "secret1");
        assertEquals("kasir2", store.insertedUsername);
        assertThrows(PermissionDeniedException.class,
                () -> service.createStaff(staff, "X", "xuser", "secret1"));
        assertThrows(PermissionDeniedException.class, () -> service.listUsers(staff));
    }

    @Test void administratorAccountCannotBeResetOrDeactivatedFromPanel() throws Exception {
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
