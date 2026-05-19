package com.ecommerce.notificationservice.service;

import com.ecommerce.orderservice.dto.OrderCreatedEvent;
import com.ecommerce.notificationservice.entity.NotificationLog;
import com.ecommerce.notificationservice.enums.NotificationStatus;
import com.ecommerce.notificationservice.enums.NotificationType;
import com.ecommerce.notificationservice.repository.NotificationLogRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.messaging.handler.annotation.Headers;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * NotificationService for handling notification business logic.
 * Consumes OrderCreatedEvent from Kafka and sends notifications (Email/SMS).
 */
@Slf4j
@Service
public class NotificationService {

    @Autowired
    private NotificationLogRepository notificationLogRepository;

    /**
     * Kafka consumer method to listen to order-topic and send notifications.
     *
     * @param event the OrderCreatedEvent
     * @param acknowledgment manual acknowledgment
     */
    @Transactional
    @KafkaListener(
            topics = "${kafka.topics.order-topic:order-topic}",
            groupId = "${spring.kafka.consumer.group-id:notification-service-group}",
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

            // Send Email notification
            sendEmailNotification(event, correlationId);

            // Send SMS notification
            sendSmsNotification(event, correlationId);

            // Acknowledge message after successful processing
            acknowledgment.acknowledge();
            log.info("Message acknowledged successfully for order: {}", event.getOrderReference());

        } catch (Exception e) {
            log.error("Error processing OrderCreatedEvent: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to process order event", e);
        }
    }

    /**
     * Sends Email notification to customer.
     *
     * @param event the OrderCreatedEvent
     * @param correlationId the correlation ID for tracking
     */
    @Transactional
    public void sendEmailNotification(OrderCreatedEvent event, String correlationId) {
        try {
            log.info("Sending email notification to: {}", event.getCustomerEmail());

            // Simulate email sending (in real scenario, integrate with email service)
            String emailSubject = "Order Confirmation - " + event.getOrderReference();
            String emailBody = buildEmailBody(event);

            // Simulate API call to email service
            simulateEmailSending(event.getCustomerEmail(), emailSubject, emailBody);

            // Log notification
            NotificationLog notificationLog = NotificationLog.builder()
                    .orderId(event.getOrderId())
                    .customerId(event.getCustomerId())
                    .customerEmail(event.getCustomerEmail())
                    .customerPhone(event.getCustomerPhone())
                    .notificationType(NotificationType.EMAIL)
                    .subject(emailSubject)
                    .message(emailBody)
                    .status(NotificationStatus.SENT)
                    .retryCount(0)
                    .correlationId(correlationId)
                    .sentAt(LocalDateTime.now())
                    .build();

            notificationLogRepository.save(notificationLog);
            log.info("Email notification logged for order: {}", event.getOrderReference());

        } catch (Exception e) {
            log.error("Failed to send email notification for order: {}", event.getOrderReference(), e);

            // Log failed notification
            NotificationLog notificationLog = NotificationLog.builder()
                    .orderId(event.getOrderId())
                    .customerId(event.getCustomerId())
                    .customerEmail(event.getCustomerEmail())
                    .customerPhone(event.getCustomerPhone())
                    .notificationType(NotificationType.EMAIL)
                    .status(NotificationStatus.FAILED)
                    .retryCount(0)
                    .errorMessage(e.getMessage())
                    .correlationId(correlationId)
                    .build();

            notificationLogRepository.save(notificationLog);
            throw e;
        }
    }

    /**
     * Sends SMS notification to customer.
     *
     * @param event the OrderCreatedEvent
     * @param correlationId the correlation ID for tracking
     */
    @Transactional
    public void sendSmsNotification(OrderCreatedEvent event, String correlationId) {
        try {
            log.info("Sending SMS notification to: {}", event.getCustomerPhone());

            // Simulate SMS sending
            String smsBody = buildSmsBody(event);

            // Simulate API call to SMS service
            simulateSmsSending(event.getCustomerPhone(), smsBody);

            // Log notification
            NotificationLog notificationLog = NotificationLog.builder()
                    .orderId(event.getOrderId())
                    .customerId(event.getCustomerId())
                    .customerEmail(event.getCustomerEmail())
                    .customerPhone(event.getCustomerPhone())
                    .notificationType(NotificationType.SMS)
                    .message(smsBody)
                    .status(NotificationStatus.SENT)
                    .retryCount(0)
                    .correlationId(correlationId)
                    .sentAt(LocalDateTime.now())
                    .build();

            notificationLogRepository.save(notificationLog);
            log.info("SMS notification logged for order: {}", event.getOrderReference());

        } catch (Exception e) {
            log.error("Failed to send SMS notification for order: {}", event.getOrderReference(), e);

            // Log failed notification
            NotificationLog notificationLog = NotificationLog.builder()
                    .orderId(event.getOrderId())
                    .customerId(event.getCustomerId())
                    .customerEmail(event.getCustomerEmail())
                    .customerPhone(event.getCustomerPhone())
                    .notificationType(NotificationType.SMS)
                    .status(NotificationStatus.FAILED)
                    .retryCount(0)
                    .errorMessage(e.getMessage())
                    .correlationId(correlationId)
                    .build();

            notificationLogRepository.save(notificationLog);
            throw e;
        }
    }

    /**
     * Builds email body for order confirmation.
     *
     * @param event the OrderCreatedEvent
     * @return email body content
     */
    private String buildEmailBody(OrderCreatedEvent event) {
        return String.format(
                "Subject: Order Confirmation\n\n" +
                "Dear Customer,\n\n" +
                "Your order has been confirmed!\n\n" +
                "Order Reference: %s\n" +
                "Product: %s\n" +
                "Quantity: %d\n" +
                "Total Amount: $%s\n" +
                "Shipping Address: %s\n\n" +
                "Thank you for your purchase!\n\n" +
                "Best regards,\nE-Commerce Team",
                event.getOrderReference(),
                event.getProductName(),
                event.getQuantity(),
                event.getTotalAmount(),
                event.getShippingAddress()
        );
    }

    /**
     * Builds SMS body for order confirmation.
     *
     * @param event the OrderCreatedEvent
     * @return SMS body content
     */
    private String buildSmsBody(OrderCreatedEvent event) {
        return String.format(
                "Order Confirmed! Ref: %s | Product: %s | Qty: %d | Total: $%s",
                event.getOrderReference(),
                event.getProductName(),
                event.getQuantity(),
                event.getTotalAmount()
        );
    }

    /**
     * Simulates sending an email (in production, use actual email service).
     *
     * @param email the recipient email
     * @param subject the email subject
     * @param body the email body
     */
    private void simulateEmailSending(String email, String subject, String body) {
        log.info("Simulating email delivery to: {}", email);
        log.debug("Email Subject: {}", subject);
        log.debug("Email Body: {}", body);
        // In production, integrate with SendGrid, AWS SES, etc.
    }

    /**
     * Simulates sending an SMS (in production, use actual SMS service).
     *
     * @param phone the recipient phone number
     * @param message the SMS message
     */
    private void simulateSmsSending(String phone, String message) {
        log.info("Simulating SMS delivery to: {}", phone);
        log.debug("SMS Message: {}", message);
        // In production, integrate with Twilio, AWS SNS, etc.
    }

}

