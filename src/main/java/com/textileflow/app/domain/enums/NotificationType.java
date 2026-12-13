package com.textileflow.app.domain.enums;

public enum NotificationType {
    OVERDUE("Overdue"),
    SHORTAGE("Shortage"),
    TASK_DONE("Task done"),
    UPDATE("Update");

    private final String label;

    NotificationType(String label) { this.label = label; }
    public String getLabel() { return label; }
}
