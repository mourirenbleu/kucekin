package dao;

import db.DatabaseConnection;
import model.*;
import service.CatalogService;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ServiceDAO implements CatalogService.ServiceStore {
    @Override
    public void insert(LaundryService service) throws SQLException {
        String sql = "INSERT INTO services(service_name,service_type,pricing_unit,unit_price,"
                + "additional_fee,estimated_days,is_active) VALUES(?,?,?,?,?,?,TRUE)";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindService(ps, service);
            ps.executeUpdate();
        }
    }

    @Override
    public void update(LaundryService service) throws SQLException {
        String sql = "UPDATE services SET service_name=?,service_type=?,pricing_unit=?,unit_price=?,"
                + "additional_fee=?,estimated_days=? WHERE service_id=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bindService(ps, service);
            ps.setInt(7, service.getServiceId());
            ps.executeUpdate();
        }
    }

    @Override
    public void setActive(int serviceId, boolean active) throws SQLException {
        String sql = "UPDATE services SET is_active=? WHERE service_id=?";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, serviceId);
            ps.executeUpdate();
        }
    }

    @Override
    public LaundryService findById(int serviceId) throws SQLException {
        String sql = "SELECT * FROM services WHERE service_id=? AND is_active=TRUE";
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, serviceId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<LaundryService> findAll() throws SQLException {
        return findAll(false);
    }

    @Override
    public List<LaundryService> findAll(boolean includeInactive) throws SQLException {
        String sql = "SELECT * FROM services " + (includeInactive ? "" : "WHERE is_active=TRUE ")
                + "ORDER BY service_name";
        List<LaundryService> services = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) services.add(map(rs));
        }
        return services;
    }

    private void bindService(PreparedStatement ps, LaundryService service) throws SQLException {
        ps.setString(1, service.getServiceName().trim());
        ps.setString(2, service.getServiceType().name());
        ps.setString(3, service.getPricingUnit().name());
        ps.setBigDecimal(4, service.getUnitPrice());
        ps.setBigDecimal(5, service.getAdditionalFee());
        ps.setInt(6, service.getEstimatedDays());
    }

    private LaundryService map(ResultSet rs) throws SQLException {
        ServiceType type = ServiceType.fromDatabase(rs.getString("service_type"));
        LaundryService service = type.create(rs.getInt("service_id"), rs.getString("service_name"),
                PricingUnit.valueOf(rs.getString("pricing_unit")), rs.getBigDecimal("unit_price"),
                rs.getBigDecimal("additional_fee"), rs.getInt("estimated_days"));
        service.setActive(rs.getBoolean("is_active"));
        return service;
    }
}