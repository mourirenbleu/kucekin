-- SATU-SATUNYA sumber skema database Kucek.in.
-- DatabaseInitializer memuat file ini (terpaket sebagai /db/kucekin.sql);
-- jangan menyalin definisi tabel ke Java. File ini juga dapat dijalankan manual di MySQL.
CREATE DATABASE IF NOT EXISTS kucekin;
USE kucekin;

CREATE TABLE IF NOT EXISTS users (
    user_id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    username VARCHAR(60) NOT NULL UNIQUE,
    password_hash CHAR(64) NOT NULL,
    role VARCHAR(20) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS customers (
    customer_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_name VARCHAR(120) NOT NULL,
    phone_number VARCHAR(30) NOT NULL,
    address VARCHAR(255),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS services (
    service_id INT AUTO_INCREMENT PRIMARY KEY,
    service_name VARCHAR(120) NOT NULL,
    service_type VARCHAR(30) NOT NULL,
    pricing_unit VARCHAR(10) NOT NULL,
    unit_price DECIMAL(14,2) NOT NULL,
    additional_fee DECIMAL(14,2) NOT NULL DEFAULT 0,
    estimated_days INT NOT NULL DEFAULT 1,
    is_active BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS orders (
    order_id INT AUTO_INCREMENT PRIMARY KEY,
    order_code VARCHAR(40) NOT NULL UNIQUE,
    customer_id INT NOT NULL,
    staff_id INT NOT NULL,
    order_date DATETIME NOT NULL,
    total_price DECIMAL(14,2) NOT NULL,
    order_status VARCHAR(30) NOT NULL,
    payment_status VARCHAR(20) NOT NULL DEFAULT 'UNPAID',
    notes VARCHAR(500),
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers(customer_id),
    CONSTRAINT fk_orders_staff FOREIGN KEY (staff_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS order_details (
    order_detail_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    service_id INT NOT NULL,
    quantity DECIMAL(12,3) NOT NULL,
    pricing_unit VARCHAR(10) NOT NULL,
    unit_price_snapshot DECIMAL(14,2) NOT NULL,
    additional_fee_snapshot DECIMAL(14,2) NOT NULL,
    subtotal DECIMAL(14,2) NOT NULL,
    CONSTRAINT fk_detail_order FOREIGN KEY (order_id) REFERENCES orders(order_id) ON DELETE CASCADE,
    CONSTRAINT fk_detail_service FOREIGN KEY (service_id) REFERENCES services(service_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS payments (
    payment_id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL UNIQUE,
    amount_paid DECIMAL(14,2) NOT NULL,
    payment_date DATETIME NOT NULL,
    payment_method VARCHAR(20) NOT NULL,
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders(order_id)
) ENGINE=InnoDB;

-- Daily sequence used to reserve order codes atomically, e.g. KCK-20261218-0001.
CREATE TABLE IF NOT EXISTS order_code_sequences (
    sequence_date DATE PRIMARY KEY,
    last_number INT NOT NULL
) ENGINE=InnoDB;

-- If codes in the new format already exist (for example after restoring an
-- orders table without this sequence table), continue after the highest one.
INSERT INTO order_code_sequences(sequence_date, last_number)
SELECT STR_TO_DATE(SUBSTRING(order_code, 5, 8), '%Y%m%d'),
       MAX(CAST(SUBSTRING(order_code, 14) AS UNSIGNED))
FROM orders
WHERE order_code REGEXP '^KCK-[0-9]{8}-[0-9]{4,}$'
GROUP BY STR_TO_DATE(SUBSTRING(order_code, 5, 8), '%Y%m%d')
ON DUPLICATE KEY UPDATE last_number = GREATEST(last_number, VALUES(last_number));
