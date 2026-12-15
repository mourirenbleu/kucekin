package com.kucekin.model;

public enum UserRole {
    ADMIN, STAFF;

    public String getLabel() {
        return this == ADMIN ? "Admin" : "Kasir";
    }
}
