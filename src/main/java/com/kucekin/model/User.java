package com.kucekin.model;

public abstract class User {
    private int userId;
    private String fullName;
    private String username;
    private String passwordHash;
    private UserRole role;

    protected User(int userId, String fullName, String username, String passwordHash, UserRole role) {
        this.userId = userId;
        this.fullName = fullName;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }
    public abstract String getDashboardType();

    /** Polymorphic permission checks; callers must not branch on role for these. */
    public abstract boolean canManageUsers();
    public abstract boolean canViewReports();
    public abstract boolean canDeleteCustomer();
    public abstract boolean canManageServices();

    @Override public String toString() { return fullName + " (" + role.getLabel() + ")"; }
}
