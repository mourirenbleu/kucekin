package com.kucekin.dao;

import com.kucekin.config.DatabaseConnection;
import com.kucekin.model.Customer;
import com.kucekin.service.CustomerService;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO implements CustomerService.CustomerStore {
    public void insert(Customer customer) throws SQLException {
        String sql = "INSERT INTO customers(customer_name,phone_number,address,is_active) VALUES(?,?,?,TRUE)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, customer.getCustomerName().trim()); ps.setString(2, customer.getPhoneNumber().trim());
            ps.setString(3, customer.getAddress()); ps.executeUpdate();
        }
    }
    public void update(Customer customer) throws SQLException {
        String sql = "UPDATE customers SET customer_name=?,phone_number=?,address=? WHERE customer_id=?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, customer.getCustomerName().trim()); ps.setString(2, customer.getPhoneNumber().trim());
            ps.setString(3, customer.getAddress()); ps.setInt(4, customer.getCustomerId()); ps.executeUpdate();
        }
    }
    public void deleteById(int customerId) throws SQLException { setActive(customerId, false); }
    public void setActive(int customerId, boolean active) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE customers SET is_active=? WHERE customer_id=?")) {
            ps.setBoolean(1, active); ps.setInt(2, customerId); ps.executeUpdate();
        }
    }
    public List<Customer> findInactive() throws SQLException {
        List<Customer> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM customers WHERE is_active=FALSE ORDER BY customer_name");
             ResultSet rs = ps.executeQuery()) { while (rs.next()) list.add(map(rs)); }
        return list;
    }
    public Customer findById(int customerId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM customers WHERE customer_id=? AND is_active=TRUE")) {
            ps.setInt(1, customerId); try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }
    public List<Customer> findAll() throws SQLException {
        List<Customer> list = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM customers WHERE is_active=TRUE ORDER BY customer_name"); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }
    private Customer map(ResultSet rs) throws SQLException {
        Customer c = new Customer(rs.getInt("customer_id"), rs.getString("customer_name"),
                rs.getString("phone_number"), rs.getString("address"));
        c.setActive(rs.getBoolean("is_active")); return c;
    }
}
