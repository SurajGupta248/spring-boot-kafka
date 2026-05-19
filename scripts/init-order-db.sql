-- Init script for Order Database

USE order_db;

-- Create orders table
CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    customer_email VARCHAR(255) NOT NULL,
    customer_phone VARCHAR(20),
    product_id BIGINT NOT NULL,
    product_name VARCHAR(255) NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(19, 2) NOT NULL,
    total_amount DECIMAL(19, 2) NOT NULL,
    shipping_address VARCHAR(500) NOT NULL,
    status VARCHAR(50) NOT NULL,
    order_reference VARCHAR(100) UNIQUE,
    notes VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version BIGINT DEFAULT 0,

    INDEX idx_order_id (id),
    INDEX idx_customer_id (customer_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Insert sample data
INSERT INTO orders (customer_id, customer_email, customer_phone, product_id, product_name, quantity, unit_price, total_amount, shipping_address, status, order_reference)
VALUES
(1, 'customer1@example.com', '+1234567890', 101, 'Laptop', 1, 999.99, 999.99, '123 Main St, City', 'PENDING', 'ORD-SAMPLE-001'),
(2, 'customer2@example.com', '+0987654321', 102, 'Mouse', 2, 29.99, 59.98, '456 Oak Ave, Town', 'PENDING', 'ORD-SAMPLE-002');

