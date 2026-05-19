package com.ecommerce.orderservice.enums;

/**
 * OrderStatus enum representing different states of an order in the system.
 */
public enum OrderStatus {
    PENDING("Order is pending"),
    CONFIRMED("Order is confirmed by notification service"),
    INVENTORY_UPDATED("Inventory has been updated"),
    COMPLETED("Order is completed"),
    CANCELLED("Order is cancelled"),
    FAILED("Order processing failed");

    private final String description;

    OrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

