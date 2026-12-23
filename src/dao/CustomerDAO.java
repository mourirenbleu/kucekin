package dao;

import db.DatabaseConnection;
import model.Customer;
import service.CustomerService;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO implements CustomerService.CustomerStore {
    @Override
    public void insert(Customer customer) throws SQLException {
        String sql = "INSERT INTO customers(customer_name,phone_number,address,is_active) VALUES(?,?,?,TRUE)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindCustomer(ps, customer);
            ps.executeUpdate();
        }
    }

    @Override
    public void update(Customer customer) throws SQLException {
        String sql = "UPDATE customers SET customer_name=?,phone_number=?,address=? WHERE customer_id=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindCustomer(ps, customer);
            ps.setInt(4, customer.getCustomerId());
            ps.executeUpdate();
        }
    }
    
    @Override
    public void deleteById(int customerId) throws SQLException {
        setActive(customerId, false);
    }

    @Override
    public void setActive(int customerId, boolean active) throws SQLException {
        String sql = "UPDATE customers SET is_active=? WHERE customer_id=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, customerId);
            ps.executeUpdate();
        }
    }

    @Override
    public List<Customer> findAll() throws SQLException {
        return findByActive(true);
    }

    @Override
    public List<Customer> findInactive() throws SQLException {
        return findByActive(false);
    }

    private List<Customer> findByActive(boolean active) throws SQLException {
        String sql = "SELECT * FROM customers WHERE is_active=? ORDER BY customer_name";
        List<Customer> customers = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) customers.add(map(rs));
            }
        }
        return customers;
    }

    @Override
    public Customer findById(int customerId) throws SQLException {
        String sql = "SELECT * FROM customers WHERE customer_id=? AND is_active=TRUE";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private void bindCustomer(PreparedStatement ps, Customer customer) throws SQLException {
        ps.setString(1, customer.getCustomerName().trim());
        ps.setString(2, customer.getPhoneNumber().trim());
        ps.setString(3, customer.getAddress());
    }

    private Customer map(ResultSet rs) throws SQLException {
        Customer customer = new Customer(rs.getInt("customer_id"), rs.getString("customer_name"),
                rs.getString("phone_number"), rs.getString("address"));
        customer.setActive(rs.getBoolean("is_active"));
        return customer;
    }
}