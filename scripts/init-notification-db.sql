-- Init script for Notification Database

USE notification_db;

-- Create notification_logs table
CREATE TABLE IF NOT EXISTS notification_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    customer_email VARCHAR(255) NOT NULL,
    customer_phone VARCHAR(20),
    notification_type VARCHAR(50) NOT NULL,
    subject VARCHAR(255),
    message LONGTEXT,
    status VARCHAR(50) NOT NULL,
    retry_count INT DEFAULT 0,
    error_message LONGTEXT,
    correlation_id VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    sent_at TIMESTAMP,
    version BIGINT DEFAULT 0,

    INDEX idx_order_id (order_id),
    INDEX idx_customer_id (customer_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Create index for notification retrieval
CREATE INDEX idx_correlation_id ON notification_logs(correlation_id);

