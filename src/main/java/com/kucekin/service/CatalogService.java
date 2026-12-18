package com.kucekin.service;

import com.kucekin.dao.ServiceDAO;
import com.kucekin.exception.PermissionDeniedException;
import com.kucekin.model.LaundryService;
import com.kucekin.model.User;

import java.sql.SQLException;
import java.util.List;

/** Laundry-service catalogue use cases with centralized validation/permissions. */
public class CatalogService {
    public interface ServiceStore {
        void insert(LaundryService service) throws SQLException;
        void update(LaundryService service) throws SQLException;
        void setActive(int serviceId, boolean active) throws SQLException;
        LaundryService findById(int serviceId) throws SQLException;
        List<LaundryService> findAll(boolean includeInactive) throws SQLException;
    }

    private final ServiceStore store;

    public CatalogService() { this(new ServiceDAO()); }
    public CatalogService(ServiceStore store) { this.store = store; }

    public List<LaundryService> listServices(boolean includeInactive) throws SQLException {
        return store.findAll(includeInactive);
    }
    public void createService(User actor, LaundryService service) throws SQLException {
        requireCanManageServices(actor);
        store.insert(InputValidator.validateService(service));
    }
    public void updateService(User actor, LaundryService service) throws SQLException {
        requireCanManageServices(actor);
        if (service != null) InputValidator.requirePositiveId(service.getServiceId(), "Layanan");
        store.update(InputValidator.validateService(service));
    }
    public void setServiceActive(User actor, int serviceId, boolean active) throws SQLException {
        requireCanManageServices(actor);
        InputValidator.requirePositiveId(serviceId, "Layanan");
        store.setActive(serviceId, active);
    }

    private static void requireCanManageServices(User actor) {
        if (actor == null || !actor.canManageServices()) {
            throw new PermissionDeniedException("Anda tidak memiliki izin mengelola layanan.");
        }
    }
}
