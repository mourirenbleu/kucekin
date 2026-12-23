package service;

import dao.ServiceDAO;
import exception.PermissionDeniedException;
import model.LaundryService;
import model.User;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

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
    public List<LaundryService> listInactiveServices() throws SQLException {
        List<LaundryService> inactive = new ArrayList<>();
        for (LaundryService service : store.findAll(true)) {
            if (!service.isActive()) inactive.add(service);
        }
        return inactive;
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