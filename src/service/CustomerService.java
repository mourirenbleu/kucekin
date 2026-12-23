package service;

import dao.CustomerDAO;
import exception.PermissionDeniedException;
import model.Customer;
import model.User;

import java.sql.SQLException;
import java.util.List;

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
    public void reactivateCustomer(User actor, int customerId) throws SQLException {
        requireCanManageCustomers(actor);
        setCustomerActive(customerId, true);
    }
    public Customer findCustomer(int customerId) throws SQLException {
        InputValidator.requirePositiveId(customerId, "Pelanggan");
        return store.findById(customerId);
    }
    public void createCustomer(User actor, Customer customer) throws SQLException {
        requireCanManageCustomers(actor);
        store.insert(InputValidator.validateCustomer(customer));
    }
    public void updateCustomer(User actor, Customer customer) throws SQLException {
        requireCanManageCustomers(actor);
        if (customer != null) InputValidator.requirePositiveId(customer.getCustomerId(), "Pelanggan");
        store.update(InputValidator.validateCustomer(customer));
    }
    public void deactivateCustomer(User actor, int customerId) throws SQLException {
        requireCanManageCustomers(actor);
        if (!actor.canDeleteCustomer()) {
            throw new PermissionDeniedException("Anda tidak memiliki izin menonaktifkan pelanggan.");
        }
        setCustomerActive(customerId, false);
    }

    private void requireCanManageCustomers(User actor) {
        if (actor == null || !actor.canManageCustomers()) {
            throw new PermissionDeniedException("Hanya Kasir yang dapat mengelola data pelanggan.");
        }
    }

    private void setCustomerActive(int customerId, boolean active) throws SQLException {
        InputValidator.requirePositiveId(customerId, "Pelanggan");
        store.setActive(customerId, active);
    }
}