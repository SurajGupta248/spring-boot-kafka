package com.ecommerce.inventoryservice.controller;

import com.ecommerce.inventoryservice.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * InventoryController for exposing Inventory Service REST APIs.
 * Handles HTTP requests for inventory retrieval and management.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/inventory")
@Tag(name = "Inventory API", description = "APIs for managing inventory")
public class InventoryController {

    @Autowired
    private InventoryService inventoryService;

    /**
     * Gets inventory quantity for a product.
     * GET /api/v1/inventory/{productId}
     *
     * @param productId the product ID
     * @return ResponseEntity with inventory quantity and HTTP 200 OK status
     */
    @GetMapping("/{productId}")
    @Operation(
            summary = "Get inventory quantity",
            description = "Retrieves current inventory quantity for a product",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Inventory retrieved successfully"),
                    @ApiResponse(responseCode = "404", description = "Product not found in inventory"),
                    @ApiResponse(responseCode = "500", description = "Internal server error")
            }
    )
    public ResponseEntity<Integer> getInventoryQuantity(@PathVariable Long productId) {
        log.info("Received request to get inventory quantity for product: {}", productId);

        Integer quantity = inventoryService.getInventoryQuantity(productId);
        return ResponseEntity.ok(quantity);
    }

    /**
     * Health check endpoint.
     * GET /api/v1/inventory/health
     *
     * @return ResponseEntity with success message
     */
    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Health check endpoint for inventory service")
    public ResponseEntity<String> health() {
        log.info("Health check endpoint called");
        return ResponseEntity.ok("Inventory Service is running!");
    }

    /**
     * Service info endpoint.
     * GET /api/v1/inventory/info
     *
     * @return ResponseEntity with service information
     */
    @GetMapping("/info")
    @Operation(summary = "Service info", description = "Returns service information")
    public ResponseEntity<String> info() {
        log.info("Info endpoint called");
        return ResponseEntity.ok("Inventory Service - Consumes order events from Kafka and updates product stock");
    }

}


