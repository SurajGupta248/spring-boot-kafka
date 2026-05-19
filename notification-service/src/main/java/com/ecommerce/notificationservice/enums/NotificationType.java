package com.ecommerce.notificationservice.enums;

/**
 * NotificationType enum for different types of notifications.
 */
public enum NotificationType {
    EMAIL("Email notification"),
    SMS("SMS notification"),
    PUSH("Push notification");

    private final String description;

    NotificationType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

