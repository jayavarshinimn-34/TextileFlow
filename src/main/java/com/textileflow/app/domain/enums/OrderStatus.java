package com.textileflow.app.domain.enums;

public enum OrderStatus {
    ON_TRACK("On track"),
    DELAYED("Delayed"),
    COMPLETED("Completed"),
    NOT_STARTED("Not started");

    private final String label;

    OrderStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
