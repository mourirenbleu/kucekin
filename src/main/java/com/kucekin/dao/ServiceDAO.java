package com.kucekin.dao;

import com.kucekin.config.DatabaseConnection;
import com.kucekin.model.*;
import java.sql.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ServiceDAO {
    public void insert(LaundryService service) throws SQLException {
        String sql = "INSERT INTO services(service_name,service_type,pricing_unit,unit_price,additional_fee,estimated_days,is_active) VALUES(?,?,?,?,?,?,TRUE)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, service); ps.executeUpdate();
        }
    }
    public void update(LaundryService service) throws SQLException {
        String sql = "UPDATE services SET service_name=?,service_type=?,pricing_unit=?,unit_price=?,additional_fee=?,estimated_days=? WHERE service_id=?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, service); ps.setInt(7, service.getServiceId()); ps.executeUpdate();
        }
    }
    public void setActive(int serviceId, boolean active) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(
                "UPDATE services SET is_active=? WHERE service_id=?")) {
            ps.setBoolean(1, active); ps.setInt(2, serviceId); ps.executeUpdate();
        }
    }
    public LaundryService findById(int serviceId) throws SQLException {
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM services WHERE service_id=? AND is_active=TRUE")) {
            ps.setInt(1, serviceId); try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }
    public List<LaundryService> findAll() throws SQLException { return findAll(false); }
    public List<LaundryService> findAll(boolean includeInactive) throws SQLException {
        List<LaundryService> list = new ArrayList<>();
        String sql = "SELECT * FROM services " + (includeInactive ? "" : "WHERE is_active=TRUE ") + "ORDER BY service_name";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }
    private void bind(PreparedStatement ps, LaundryService s) throws SQLException {
        ps.setString(1, s.getServiceName().trim()); ps.setString(2, s.getServiceType());
        ps.setString(3, s.getPricingUnit().name()); ps.setBigDecimal(4, s.getUnitPrice());
        ps.setBigDecimal(5, s.getAdditionalFee()); ps.setInt(6, s.getEstimatedDays());
    }
    private LaundryService map(ResultSet rs) throws SQLException {
        int id = rs.getInt("service_id"); String name = rs.getString("service_name");
        PricingUnit unit = PricingUnit.valueOf(rs.getString("pricing_unit"));
        BigDecimal price = rs.getBigDecimal("unit_price"), fee = rs.getBigDecimal("additional_fee");
        int days = rs.getInt("estimated_days"); String type = rs.getString("service_type");
        LaundryService service = switch (type) {
            case "EXPRESS" -> new ExpressWash(id, name, unit, price, fee, days);
            case "DRY_CLEANING" -> new DryCleaning(id, name, unit, price, fee, days);
            default -> new RegularWash(id, name, unit, price, fee, days);
        };
        service.setActive(rs.getBoolean("is_active")); return service;
    }
}
