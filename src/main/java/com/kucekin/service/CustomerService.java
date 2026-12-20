package com.kucekin.service;

import com.kucekin.dao.CustomerDAO;
import com.kucekin.exception.PermissionDeniedException;
import com.kucekin.model.Customer;
import com.kucekin.model.User;

import java.sql.SQLException;
import java.util.List;

/** Customer use cases; validation and delete permission live here, not in Swing. */
public class CustomerService {
    public interface CustomerStore {
        void insert(Customer customer) throws SQLException;
        void update(Customer customer) throws SQLException;
        void deleteById(int customerId) throws SQLException;
        Customer findById(int customerId) throws SQLException;
        List<Customer> findAll() throws SQLException;
        default List<Customer> findInactive() throws SQLException { return List.of(); }
        default void setActive(int customerId, boolean active) throws SQLException {
            if (!active) deleteById(customerId);
            else throw new UnsupportedOperationException("Reaktivasi pelanggan belum didukung oleh penyimpanan ini.");
        }
    }

    private final CustomerStore store;

    public CustomerService() { this(new CustomerDAO()); }
    public CustomerService(CustomerStore store) { this.store = store; }

    public List<Customer> listCustomers() throws SQLException { return store.findAll(); }
    public List<Customer> listInactiveCustomers() throws SQLException { return store.findInactive(); }
    public void reactivateCustomer(int customerId) throws SQLException {
        InputValidator.requirePositiveId(customerId, "Pelanggan");
        store.setActive(customerId, true);
    }
    public Customer findCustomer(int customerId) throws SQLException {
        InputValidator.requirePositiveId(customerId, "Pelanggan");
        return store.findById(customerId);
    }
    public void createCustomer(Customer customer) throws SQLException {
        store.insert(InputValidator.validateCustomer(customer));
    }
    public void updateCustomer(Customer customer) throws SQLException {
        if (customer != null) InputValidator.requirePositiveId(customer.getCustomerId(), "Pelanggan");
        store.update(InputValidator.validateCustomer(customer));
    }
    public void deactivateCustomer(User actor, int customerId) throws SQLException {
        if (actor == null || !actor.canDeleteCustomer()) {
            throw new PermissionDeniedException("Anda tidak memiliki izin menonaktifkan pelanggan.");
        }
        InputValidator.requirePositiveId(customerId, "Pelanggan");
        store.setActive(customerId, false);
    }
}
