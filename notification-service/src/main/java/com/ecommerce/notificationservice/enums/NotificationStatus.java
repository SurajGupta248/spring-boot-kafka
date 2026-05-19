package com.ecommerce.notificationservice.enums;

/**
 * NotificationStatus enum for tracking notification delivery status.
 */
public enum NotificationStatus {
    PENDING("Pending delivery"),
    SENT("Successfully sent"),
    FAILED("Failed to send"),
    RETRYING("Retrying delivery");

    private final String description;

    NotificationStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

