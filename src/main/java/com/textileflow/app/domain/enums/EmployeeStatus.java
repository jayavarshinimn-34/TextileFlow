package com.textileflow.app.domain.enums;

public enum EmployeeStatus {
    ACTIVE("Active"),
    DELAYED("Delayed"),
    IDLE("Idle");

    private final String label;

    EmployeeStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
