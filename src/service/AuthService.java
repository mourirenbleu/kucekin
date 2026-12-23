package service;

import dao.UserDAO;
import exception.AuthenticationException;
import exception.PermissionDeniedException;
import exception.ValidationException;
import model.User;
import model.UserRole;

import java.sql.SQLException;
import java.util.List;

public class AuthService {
    public interface UserStore {
        User login(String username, String password) throws SQLException;
        List<User> findAll() throws SQLException;
        List<User> findInactive() throws SQLException;
        void insert(String fullName, String username, String password, UserRole role) throws SQLException;
        void deactivate(int userId) throws SQLException;
        void activate(int userId) throws SQLException;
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

    public List<User> listInactiveUsers(User actor) throws SQLException {
        requireCanManageUsers(actor);
        return store.findInactive();
    }

    public void createStaff(User actor, String fullName, String username, String password) throws SQLException {
        requireCanManageUsers(actor);
        InputValidator.validateNewUser(fullName, username, password);
        store.insert(fullName.trim(), username.trim(), password, UserRole.STAFF);
    }

    public void verifyAdminPassword(User actor, String adminPassword) throws SQLException {
        requireCanManageUsers(actor);
        if (adminPassword == null || adminPassword.isBlank()) {
            throw new ValidationException("Password Admin wajib diisi.");
        }
        User verified = store.login(actor.getUsername(), adminPassword);
        if (verified == null || verified.getUserId() != actor.getUserId()
                || !verified.canManageUsers()) {
            throw new AuthenticationException("Password Admin salah.");
        }
    }

    public void resetStaffPassword(User actor, int userId, String adminPassword,
                                   String newPassword) throws SQLException {
        validateUserId(actor, userId);
        verifyAdminPassword(actor, adminPassword);
        InputValidator.validatePassword(newPassword);
        if (newPassword.isBlank()) {
            throw new ValidationException("Password baru tidak boleh kosong.");
        }

        User target = requireStaffTarget(userId, false);
        if (PasswordUtil.hash(newPassword).equals(target.getPasswordHash())) {
            throw new ValidationException("Password baru tidak boleh sama dengan password lama Kasir.");
        }
        store.resetPassword(userId, newPassword);
    }

    public void deactivateStaff(User actor, int userId) throws SQLException {
        validateUserId(actor, userId);
        requireStaffTarget(userId, false);
        store.deactivate(userId);
    }

    public void reactivateStaff(User actor, int userId) throws SQLException {
        validateUserId(actor, userId);
        requireStaffTarget(userId, true);
        store.activate(userId);
    }

    private static void validateUserId(User actor, int userId) {
        requireCanManageUsers(actor);
        InputValidator.requirePositiveId(userId, "Pengguna");
    }

    private User requireStaffTarget(int userId, boolean inactive) throws SQLException {
        List<User> users = inactive ? store.findInactive() : store.findAll();
        for (User target : users) {
            if (target.getUserId() != userId) continue;
            if (target.getRole() != UserRole.STAFF) {
                throw new PermissionDeniedException("Akun Admin utama tidak dapat diubah dari panel ini.");
            }
            return target;
        }
        throw new ValidationException("Akun pengguna tidak ditemukan pada daftar ini.");
    }

    private static void requireCanManageUsers(User actor) {
        if (actor == null || !actor.canManageUsers()) {
            throw new PermissionDeniedException("Anda tidak memiliki izin mengelola pengguna.");
        }
    }
}