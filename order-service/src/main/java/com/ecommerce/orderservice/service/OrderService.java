package com.ecommerce.orderservice.service;

import com.ecommerce.orderservice.dto.OrderCreatedEvent;
import com.ecommerce.orderservice.dto.OrderRequest;
import com.ecommerce.orderservice.dto.OrderResponse;
import com.ecommerce.orderservice.entity.Order;
import com.ecommerce.orderservice.enums.OrderStatus;
import com.ecommerce.orderservice.exception.InvalidOrderException;
import com.ecommerce.orderservice.exception.OrderNotFoundException;
import com.ecommerce.orderservice.repository.OrderRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * OrderService for handling order business logic.
 * Manages order creation, retrieval, and Kafka event publishing.
 */
@Slf4j
@Service
public class OrderService {

    private static final String TOPIC_NAME = "order-topic";

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private KafkaTemplate<String, OrderCreatedEvent> kafkaTemplate;

    /**
     * Creates a new order and publishes an OrderCreatedEvent to Kafka.
     *
     * @param orderRequest the order request containing customer and product details
     * @return OrderResponse containing the created order details
     */
    @Transactional
    public OrderResponse createOrder(OrderRequest orderRequest) {
        log.info("Creating order for customer: {}", orderRequest.getCustomerId());

        // Validate order request
        validateOrderRequest(orderRequest);

        // Calculate total amount
        BigDecimal totalAmount = orderRequest.getUnitPrice()
                .multiply(BigDecimal.valueOf(orderRequest.getQuantity()));

        // Create order entity
        String orderReference = generateOrderReference();
        Order order = Order.builder()
                .customerId(orderRequest.getCustomerId())
                .customerEmail(orderRequest.getCustomerEmail())
                .customerPhone(orderRequest.getCustomerPhone())
                .productId(orderRequest.getProductId())
                .productName(orderRequest.getProductName())
                .quantity(orderRequest.getQuantity())
                .unitPrice(orderRequest.getUnitPrice())
                .totalAmount(totalAmount)
                .shippingAddress(orderRequest.getShippingAddress())
                .status(OrderStatus.PENDING)
                .orderReference(orderReference)
                .notes(orderRequest.getNotes())
                .createdAt(LocalDateTime.now())
                .build();

        // Save order to database
        Order savedOrder = orderRepository.save(order);
        log.info("Order created successfully with reference: {}", orderReference);

        // Publish Kafka event
        publishOrderCreatedEvent(savedOrder);

        // Build and return response
        return OrderResponse.builder()
                .id(savedOrder.getId())
                .customerId(savedOrder.getCustomerId())
                .customerEmail(savedOrder.getCustomerEmail())
                .orderReference(savedOrder.getOrderReference())
                .productName(savedOrder.getProductName())
                .quantity(savedOrder.getQuantity())
                .unitPrice(savedOrder.getUnitPrice())
                .totalAmount(savedOrder.getTotalAmount())
                .status(savedOrder.getStatus().toString())
                .createdAt(savedOrder.getCreatedAt())
                .message("Order created successfully and sent for processing")
                .build();
    }

    /**
     * Retrieves an order by ID.
     *
     * @param orderId the order ID
     * @return OrderResponse containing the order details
     */
    public OrderResponse getOrderById(Long orderId) {
        log.info("Retrieving order with ID: {}", orderId);

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with ID: " + orderId));

        return mapOrderToResponse(order);
    }

    /**
     * Retrieves all orders for a specific customer.
     *
     * @param customerId the customer ID
     * @return list of OrderResponse objects
     */
    public List<OrderResponse> getOrdersByCustomerId(Long customerId) {
        log.info("Retrieving orders for customer: {}", customerId);

        List<Order> orders = orderRepository.findByCustomerId(customerId);
        return orders.stream()
                .map(this::mapOrderToResponse)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves an order by its order reference.
     *
     * @param orderReference the order reference
     * @return OrderResponse containing the order details
     */
    public OrderResponse getOrderByReference(String orderReference) {
        log.info("Retrieving order with reference: {}", orderReference);

        Order order = orderRepository.findByOrderReference(orderReference)
                .orElseThrow(() -> new OrderNotFoundException("Order not found with reference: " + orderReference));

        return mapOrderToResponse(order);
    }

    /**
     * Validates order request data.
     *
     * @param orderRequest the order request to validate
     */
    private void validateOrderRequest(OrderRequest orderRequest) {
        if (orderRequest.getQuantity() <= 0) {
            throw new InvalidOrderException("Quantity must be greater than 0");
        }

        if (orderRequest.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOrderException("Unit price must be greater than 0");
        }
    }

    /**
     * Publishes OrderCreatedEvent to Kafka topic.
     *
     * @param order the order entity
     */
    private void publishOrderCreatedEvent(Order order) {
        try {
            String correlationId = UUID.randomUUID().toString();

            OrderCreatedEvent event = OrderCreatedEvent.builder()
                    .orderId(order.getId())
                    .customerId(order.getCustomerId())
                    .customerEmail(order.getCustomerEmail())
                    .customerPhone(order.getCustomerPhone())
                    .productId(order.getProductId())
                    .productName(order.getProductName())
                    .quantity(order.getQuantity())
                    .unitPrice(order.getUnitPrice())
                    .totalAmount(order.getTotalAmount())
                    .shippingAddress(order.getShippingAddress())
                    .orderReference(order.getOrderReference())
                    .timestamp(LocalDateTime.now())
                    .correlationId(correlationId)
                    .build();

            // Build message with headers
            Message<OrderCreatedEvent> message = MessageBuilder
                    .withPayload(event)
                    .setHeader(KafkaHeaders.TOPIC, TOPIC_NAME)
                    // Some versions of Spring Kafka may not expose a MESSAGE_KEY constant.
                    // Use the documented header name directly to set the message key for Kafka.
                    .setHeader("kafka_messageKey", order.getOrderReference())
                    .setHeader("correlationId", correlationId)
                    .build();

            // Send to Kafka
            kafkaTemplate.send(message);
            log.info("OrderCreatedEvent published to Kafka for order: {}", order.getOrderReference());

        } catch (Exception e) {
            log.error("Failed to publish OrderCreatedEvent for order: {}", order.getId(), e);
            throw new RuntimeException("Failed to publish order event", e);
        }
    }

    /**
     * Generates a unique order reference.
     *
     * @return order reference string
     */
    private String generateOrderReference() {
        return "ORD-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /**
     * Maps Order entity to OrderResponse DTO.
     *
     * @param order the order entity
     * @return OrderResponse DTO
     */
    private OrderResponse mapOrderToResponse(Order order) {
        return OrderResponse.builder()
                .id(order.getId())
                .customerId(order.getCustomerId())
                .customerEmail(order.getCustomerEmail())
                .orderReference(order.getOrderReference())
                .productName(order.getProductName())
                .quantity(order.getQuantity())
                .unitPrice(order.getUnitPrice())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus().toString())
                .createdAt(order.getCreatedAt())
                .build();
    }

}

