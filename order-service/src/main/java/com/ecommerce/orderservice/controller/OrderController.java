package com.ecommerce.orderservice.controller;

import com.ecommerce.orderservice.dto.OrderRequest;
import com.ecommerce.orderservice.dto.OrderResponse;
import com.ecommerce.orderservice.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * OrderController for exposing Order REST APIs.
 * Handles HTTP requests for order creation and retrieval.
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/orders")
@Tag(name = "Order API", description = "APIs for managing orders")
public class OrderController {

    @Autowired
    private OrderService orderService;

    /**
     * Creates a new order.
     * POST /api/v1/orders
     *
     * @param orderRequest the order request DTO
     * @return ResponseEntity with OrderResponse and HTTP 201 Created status
     */
    @PostMapping
    @Operation(
            summary = "Create a new order",
            description = "Creates a new order and publishes an event to Kafka",
            responses = {
                    @ApiResponse(responseCode = "201", description = "Order created successfully",
                            content = @Content(mediaType = "application/json", schema = @Schema(implementation = OrderResponse.class))),
                    @ApiResponse(responseCode = "400", description = "Invalid order request"),
                    @ApiResponse(responseCode = "500", description = "Internal server error")
            }
    )
    public ResponseEntity<OrderResponse> createOrder(@Valid @RequestBody OrderRequest orderRequest) {
        log.info("Received order creation request for customer: {}", orderRequest.getCustomerId());

        OrderResponse orderResponse = orderService.createOrder(orderRequest);
        return new ResponseEntity<>(orderResponse, HttpStatus.CREATED);
    }

    /**
     * Retrieves an order by ID.
     * GET /api/v1/orders/{orderId}
     *
     * @param orderId the order ID
     * @return ResponseEntity with OrderResponse and HTTP 200 OK status
     */
    @GetMapping("/{orderId}")
    @Operation(
            summary = "Get order by ID",
            description = "Retrieves order details by order ID",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Order retrieved successfully"),
                    @ApiResponse(responseCode = "404", description = "Order not found"),
                    @ApiResponse(responseCode = "500", description = "Internal server error")
            }
    )
    public ResponseEntity<OrderResponse> getOrderById(@PathVariable Long orderId) {
        log.info("Received request to retrieve order with ID: {}", orderId);

        OrderResponse orderResponse = orderService.getOrderById(orderId);
        return new ResponseEntity<>(orderResponse, HttpStatus.OK);
    }

    /**
     * Retrieves all orders for a customer.
     * GET /api/v1/orders/customer/{customerId}
     *
     * @param customerId the customer ID
     * @return ResponseEntity with list of OrderResponse and HTTP 200 OK status
     */
    @GetMapping("/customer/{customerId}")
    @Operation(
            summary = "Get orders by customer ID",
            description = "Retrieves all orders for a specific customer",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Orders retrieved successfully"),
                    @ApiResponse(responseCode = "500", description = "Internal server error")
            }
    )
    public ResponseEntity<List<OrderResponse>> getOrdersByCustomerId(@PathVariable Long customerId) {
        log.info("Received request to retrieve orders for customer: {}", customerId);

        List<OrderResponse> orders = orderService.getOrdersByCustomerId(customerId);
        return new ResponseEntity<>(orders, HttpStatus.OK);
    }

    /**
     * Retrieves an order by reference.
     * GET /api/v1/orders/ref/{orderReference}
     *
     * @param orderReference the order reference
     * @return ResponseEntity with OrderResponse and HTTP 200 OK status
     */
    @GetMapping("/ref/{orderReference}")
    @Operation(
            summary = "Get order by reference",
            description = "Retrieves order details by order reference",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Order retrieved successfully"),
                    @ApiResponse(responseCode = "404", description = "Order not found"),
                    @ApiResponse(responseCode = "500", description = "Internal server error")
            }
    )
    public ResponseEntity<OrderResponse> getOrderByReference(@PathVariable String orderReference) {
        log.info("Received request to retrieve order with reference: {}", orderReference);

        OrderResponse orderResponse = orderService.getOrderByReference(orderReference);
        return new ResponseEntity<>(orderResponse, HttpStatus.OK);
    }

    /**
     * Health check endpoint.
     * GET /api/v1/orders/health
     *
     * @return ResponseEntity with success message
     */
    @GetMapping("/health")
    @Operation(summary = "Health check", description = "Health check endpoint")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Order Service is running!");
    }

}

