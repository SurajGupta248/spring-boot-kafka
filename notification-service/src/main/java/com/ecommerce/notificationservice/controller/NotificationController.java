package com.ecommerce.notificationservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * NotificationController for exposing Notification Service REST APIs.
 * Provides health check and service information endpoints.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notification API", description = "APIs for notification service")
public class NotificationController {

    /**
     * Health check endpoint.
     * GET /api/v1/notifications/health
     *
     * @return ResponseEntity with success message
     */
    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Health check endpoint for notification service")
    public ResponseEntity<String> health() {
        log.info("Health check endpoint called");
        return ResponseEntity.ok("Notification Service is running!");
    }

    /**
     * Service info endpoint.
     * GET /api/v1/notifications/info
     *
     * @return ResponseEntity with service information
     */
    @GetMapping("/info")
    @Operation(summary = "Service info", description = "Returns service information")
    public ResponseEntity<String> info() {
        log.info("Info endpoint called");
        return ResponseEntity.ok("Notification Service - Consumes order events from Kafka and sends Email/SMS notifications");
    }

}

