package com.kucekin.service;

import com.kucekin.dao.UserDAO;
import com.kucekin.exception.AuthenticationException;
import com.kucekin.exception.PermissionDeniedException;
import com.kucekin.exception.ValidationException;
import com.kucekin.model.User;
import com.kucekin.model.UserRole;

import java.sql.SQLException;
import java.util.List;

/** Authentication and user-management use cases, including permission checks. */
public class AuthService {
    public interface UserStore {
        User login(String username, String password) throws SQLException;
        List<User> findAll() throws SQLException;
        void insert(String fullName, String username, String password, UserRole role) throws SQLException;
        void deactivate(int userId) throws SQLException;
        void resetPassword(int userId, String newPassword) throws SQLException;
    }

    private final UserStore store;

    public AuthService() { this(new UserDAO()); }
    public AuthService(UserStore store) { this.store = store; }

    public User login(String username, String password) throws SQLException {
        String normalizedUsername = InputValidator.validateLogin(username, password);
        User user = store.login(normalizedUsername, password);
        if (user == null) throw new AuthenticationException("Username atau password salah.");
        return user;
    }

    public List<User> listUsers(User actor) throws SQLException {
        requireCanManageUsers(actor);
        return store.findAll();
    }

    public void createStaff(User actor, String fullName, String username, String password) throws SQLException {
        requireCanManageUsers(actor);
        InputValidator.validateNewUser(fullName, username, password);
        store.insert(fullName.trim(), username.trim(), password, UserRole.STAFF);
    }

    public void resetStaffPassword(User actor, int userId, String newPassword) throws SQLException {
        requireCanManageUsers(actor);
        InputValidator.requirePositiveId(userId, "Pengguna");
        InputValidator.validatePassword(newPassword);
        requireStaffTarget(userId);
        store.resetPassword(userId, newPassword);
    }

    public void deactivateStaff(User actor, int userId) throws SQLException {
        requireCanManageUsers(actor);
        InputValidator.requirePositiveId(userId, "Pengguna");
        requireStaffTarget(userId);
        store.deactivate(userId);
    }

    private void requireStaffTarget(int userId) throws SQLException {
        User target = store.findAll().stream()
                .filter(user -> user.getUserId() == userId)
                .findFirst()
                .orElseThrow(() -> new ValidationException("Akun pengguna tidak ditemukan."));
        if (target.getRole() != UserRole.STAFF) {
            throw new PermissionDeniedException("Akun Admin utama tidak dapat diubah dari panel ini.");
        }
    }

    private static void requireCanManageUsers(User actor) {
        if (actor == null || !actor.canManageUsers()) {
            throw new PermissionDeniedException("Anda tidak memiliki izin mengelola pengguna.");
        }
    }
}
