package com.textileflow.app.domain.enums;

public enum MaterialStatus {
    OK("OK"),
    SHORTAGE("Shortage");

    private final String label;

    MaterialStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
