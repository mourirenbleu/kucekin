package com.kucekin.dao;

import com.kucekin.config.DatabaseConnection;
import com.kucekin.model.*;
import com.kucekin.service.AuthService;
import com.kucekin.service.PasswordUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO implements AuthService.UserStore {
    public User login(String username, String password) throws SQLException {
        String sql = "SELECT * FROM users WHERE username=? AND password_hash=? AND is_active=TRUE";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim()); ps.setString(2, PasswordUtil.hash(password));
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return map(rs);
            }
        }
    }
    public List<User> findAll() throws SQLException {
        List<User> users = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM users WHERE is_active=TRUE ORDER BY full_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) users.add(map(rs));
        }
        return users;
    }
    public void insert(String fullName, String username, String password, UserRole role) throws SQLException {
        String sql = "INSERT INTO users(full_name,username,password_hash,role,is_active) VALUES(?,?,?,?,TRUE)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, fullName.trim()); ps.setString(2, username.trim());
            ps.setString(3, PasswordUtil.hash(password)); ps.setString(4, role.name()); ps.executeUpdate();
        }
    }
    public void deactivate(int userId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET is_active=FALSE WHERE user_id=? AND role='STAFF'")) {
            ps.setInt(1, userId); ps.executeUpdate();
        }
    }
    public void resetPassword(int userId, String newPassword) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET password_hash=? WHERE user_id=?")) {
            ps.setString(1, PasswordUtil.hash(newPassword)); ps.setInt(2, userId); ps.executeUpdate();
        }
    }
    private User map(ResultSet rs) throws SQLException {
        int id = rs.getInt("user_id"); String name = rs.getString("full_name");
        String username = rs.getString("username"); String hash = rs.getString("password_hash");
        UserRole role = UserRole.valueOf(rs.getString("role"));
        return role == UserRole.ADMIN ? new Administrator(id, name, username, hash)
                : new Staff(id, name, username, hash);
    }
}
