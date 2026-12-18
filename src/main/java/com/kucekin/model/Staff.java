package com.kucekin.model;

public class Staff extends User {
    public Staff(int id, String name, String username, String passwordHash) {
        super(id, name, username, passwordHash, UserRole.STAFF);
    }
    @Override public String getDashboardType() { return "STAFF"; }
    @Override public boolean canManageUsers() { return false; }
    @Override public boolean canViewReports() { return false; }
    @Override public boolean canDeleteCustomer() { return false; }
    @Override public boolean canManageServices() { return false; }
}
