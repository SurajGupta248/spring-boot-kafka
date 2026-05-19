package com.ecommerce.inventoryservice.service;

import com.ecommerce.orderservice.dto.OrderCreatedEvent;
import com.ecommerce.inventoryservice.entity.Inventory;
import com.ecommerce.inventoryservice.entity.InventoryLog;
import com.ecommerce.inventoryservice.repository.InventoryLogRepository;
import com.ecommerce.inventoryservice.repository.InventoryRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Headers;
import java.util.Map;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * InventoryService for handling inventory business logic.
 * Consumes OrderCreatedEvent from Kafka and updates stock inventory.
 */
@Slf4j
@Service
public class InventoryService {

    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private InventoryLogRepository inventoryLogRepository;

    /**
     * Kafka consumer method to listen to order-topic and update inventory.
     *
     * @param event the OrderCreatedEvent
     * @param acknowledgment manual acknowledgment
     * @param headers message headers
     */
    @Transactional
    @KafkaListener(
            topics = "${kafka.topics.order-topic:order-topic}",
            groupId = "${spring.kafka.consumer.group-id:inventory-service-group}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeOrderEvent(
            @Payload OrderCreatedEvent event,
            Acknowledgment acknowledgment,
            @Headers Map<String, Object> headers) {

        try {
            String correlationId = (String) headers.get("correlationId");
            log.info("Received OrderCreatedEvent with correlationId: {} for order: {}",
                    correlationId, event.getOrderReference());

            // Update inventory
            updateInventory(event, correlationId);

            // Acknowledge message after successful processing
            acknowledgment.acknowledge();
            log.info("Message acknowledged successfully for order: {}", event.getOrderReference());

        } catch (Exception e) {
            log.error("Error processing OrderCreatedEvent: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process order event", e);
        }
    }

    /**
     * Updates inventory quantity based on order.
     *
     * @param event the OrderCreatedEvent
     * @param correlationId the correlation ID for tracking
     */
    @Transactional
    public void updateInventory(OrderCreatedEvent event, String correlationId) {
        try {
            log.info("Updating inventory for product: {} with quantity: {}",
                    event.getProductId(), event.getQuantity());

            // Fetch product inventory
            Optional<Inventory> inventoryOpt = inventoryRepository.findByProductId(event.getProductId());

            if (inventoryOpt.isEmpty()) {
                log.warn("Product not found in inventory: {}", event.getProductId());
                logInventoryUpdate(event, correlationId, -1, -1, -1, "FAILED", "Product not found");
                throw new RuntimeException("Product not found in inventory: " + event.getProductId());
            }

            Inventory inventory = inventoryOpt.get();

            // Check if sufficient stock available
            if (inventory.getQuantity() < event.getQuantity()) {
                log.warn("Insufficient stock for product: {} | Available: {} | Required: {}",
                        event.getProductId(), inventory.getQuantity(), event.getQuantity());
                logInventoryUpdate(event, correlationId, inventory.getQuantity(), inventory.getQuantity(),
                        inventory.getQuantity(), "FAILED", "Insufficient stock");
                throw new RuntimeException("Insufficient stock for product: " + event.getProductId());
            }

            // Update inventory
            int previousQuantity = inventory.getQuantity();
            int updatedQuantity = previousQuantity - event.getQuantity();
            inventory.setQuantity(updatedQuantity);

            // Save updated inventory
            inventoryRepository.save(inventory);
            log.info("Inventory updated successfully for product: {} | Previous: {} | Updated: {}",
                    event.getProductId(), previousQuantity, updatedQuantity);

            // Log inventory update
            logInventoryUpdate(event, correlationId, previousQuantity, updatedQuantity,
                    event.getQuantity().intValue(), "SUCCESS", "Order quantity deducted from inventory");

            // Check if inventory is low
            if (updatedQuantity <= inventory.getReorderLevel()) {
                log.warn("Inventory low for product: {} | Current: {} | Reorder Level: {}",
                        event.getProductId(), updatedQuantity, inventory.getReorderLevel());
            }

        } catch (Exception e) {
            log.error("Failed to update inventory for order: {}", event.getOrderReference(), e);
            throw e;
        }
    }

    /**
     * Gets current inventory for a product.
     *
     * @param productId the product ID
     * @return inventory quantity
     */
    public Integer getInventoryQuantity(Long productId) {
        log.info("Fetching inventory quantity for product: {}", productId);

        Optional<Inventory> inventory = inventoryRepository.findByProductId(productId);
        return inventory.map(Inventory::getQuantity).orElseThrow(
                () -> new RuntimeException("Product not found in inventory: " + productId)
        );
    }

    /**
     * Logs inventory update to audit trail.
     *
     * @param event the OrderCreatedEvent
     * @param correlationId the correlation ID
     * @param previousQuantity the quantity before update
     * @param updatedQuantity the quantity after update
     * @param quantityUpdated the quantity deducted
     * @param status the update status
     * @param reason the reason for update
     */
    private void logInventoryUpdate(OrderCreatedEvent event, String correlationId,
                                    int previousQuantity, int updatedQuantity,
                                    int quantityUpdated, String status, String reason) {
        try {
            InventoryLog inventoryLog = InventoryLog.builder()
                    .productId(event.getProductId())
                    .orderId(event.getOrderId())
                    .quantityUpdated(quantityUpdated)
                    .previousQuantity(previousQuantity)
                    .updatedQuantity(updatedQuantity)
                    .updateReason(reason)
                    .status(status)
                    .correlationId(correlationId)
                    .createdAt(LocalDateTime.now())
                    .build();

            inventoryLogRepository.save(inventoryLog);
            log.info("Inventory log saved for product: {} with status: {}", event.getProductId(), status);

        } catch (Exception e) {
            log.error("Failed to save inventory log: {}", e.getMessage(), e);
        }
    }

}

