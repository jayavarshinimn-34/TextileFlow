package com.textileflow.app.domain.enums;

public enum UserRole {
    ADMIN("Admin"),
    WEAVER("Weaver"),
    DYER("Dyer"),
    SUPPLIER("Supplier"),
    GARMENT_UNIT("Garment unit"),
    RETAILER("Retailer");

    private final String label;

    UserRole(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isAdmin() {
        return this == ADMIN;
    }
}
