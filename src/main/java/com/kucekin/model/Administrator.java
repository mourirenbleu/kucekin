package com.kucekin.model;

public class Administrator extends User {
    public Administrator(int id, String name, String username, String passwordHash) {
        super(id, name, username, passwordHash, UserRole.ADMIN);
    }
    @Override public String getDashboardType() { return "ADMIN"; }
    @Override public boolean canManageUsers() { return true; }
    @Override public boolean canViewReports() { return true; }
    @Override public boolean canDeleteCustomer() { return true; }
    @Override public boolean canManageServices() { return true; }
}
