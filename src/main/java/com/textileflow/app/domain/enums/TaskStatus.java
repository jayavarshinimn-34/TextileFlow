package com.textileflow.app.domain.enums;

public enum TaskStatus {
    NOT_STARTED("Not started"),
    IN_PROGRESS("In progress"),
    DELAYED("Delayed"),
    DONE("Done");

    private final String label;

    TaskStatus(String label) { this.label = label; }
    public String getLabel() { return label; }
}
