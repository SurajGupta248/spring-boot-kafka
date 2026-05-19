-- Init script for Inventory Database

USE inventory_db;

-- Create inventory table
CREATE TABLE IF NOT EXISTS inventory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL UNIQUE,
    product_name VARCHAR(255) NOT NULL,
    quantity INT NOT NULL,
    reorder_level INT NOT NULL,
    sku VARCHAR(100) UNIQUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    version BIGINT DEFAULT 0,

    INDEX idx_product_id (product_id),
    INDEX idx_quantity (quantity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Create inventory_logs table
CREATE TABLE IF NOT EXISTS inventory_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    product_id BIGINT NOT NULL,
    order_id BIGINT NOT NULL,
    quantity_updated INT NOT NULL,
    previous_quantity INT NOT NULL,
    updated_quantity INT NOT NULL,
    update_reason VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL,
    correlation_id VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_product_id (product_id),
    INDEX idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Insert sample inventory data
INSERT INTO inventory (product_id, product_name, quantity, reorder_level, sku)
VALUES
(101, 'Laptop', 50, 10, 'LAP-001'),
(102, 'Mouse', 200, 50, 'MOUSE-001'),
(103, 'Keyboard', 150, 30, 'KEY-001'),
(104, 'Monitor', 30, 5, 'MON-001'),
(105, 'USB Cable', 500, 100, 'USB-001');

