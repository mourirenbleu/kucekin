package dao;

import db.DatabaseConnection;
import model.*;
import service.AuthService;
import service.PasswordUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO implements AuthService.UserStore {
    @Override
    public User login(String username, String password) throws SQLException {
        String sql = "SELECT * FROM users WHERE username=? AND password_hash=? AND is_active=TRUE";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, PasswordUtil.hash(password));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    @Override
    public List<User> findAll() throws SQLException {
        String sql = "SELECT * FROM users WHERE is_active=TRUE ORDER BY full_name";
        List<User> users = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) users.add(map(rs));
        }
        return users;
    }

    @Override
    public void insert(String fullName, String username, String password, UserRole role) throws SQLException {
        String sql = "INSERT INTO users(full_name,username,password_hash,role,is_active) VALUES(?,?,?,?,TRUE)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fullName.trim());
            ps.setString(2, username.trim());
            ps.setString(3, PasswordUtil.hash(password));
            ps.setString(4, role.name());
            ps.executeUpdate();
        }
    }

    @Override
    public void deactivate(int userId) throws SQLException {
        String sql = "UPDATE users SET is_active=FALSE WHERE user_id=? AND role='STAFF'";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    @Override
    public void resetPassword(int userId, String newPassword) throws SQLException {
        String sql = "UPDATE users SET password_hash=? WHERE user_id=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, PasswordUtil.hash(newPassword));
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    private User map(ResultSet rs) throws SQLException {
        int id = rs.getInt("user_id");
        String name = rs.getString("full_name");
        String username = rs.getString("username");
        String hash = rs.getString("password_hash");
        UserRole role = UserRole.valueOf(rs.getString("role"));

        if (role == UserRole.ADMIN) {
            return new Administrator(id, name, username, hash);
        }
        return new Staff(id, name, username, hash);
    }
}