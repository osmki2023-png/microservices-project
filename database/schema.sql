-- Комплексне завдання №3: база даних для обох мікросервісів
CREATE DATABASE IF NOT EXISTS microservices_db
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;

USE microservices_db;

-- Таблиця для сервісу "Каталог продуктів" (Java)
CREATE TABLE IF NOT EXISTS products (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    due_date DATE,                       -- Комплексне завдання №1
    PRIMARY KEY (id)
) ENGINE=InnoDB;

-- Таблиця замовлень (сервіс "Замовлення", Python)
CREATE TABLE IF NOT EXISTS orders (
    id BIGINT NOT NULL AUTO_INCREMENT,
    total_amount DECIMAL(10, 2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    delivery_date DATE,                  -- Комплексне завдання №1: +5 днів
    PRIMARY KEY (id)
) ENGINE=InnoDB;

-- Позиції замовлення
CREATE TABLE IF NOT EXISTS order_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    -- product_id свідомо НЕ є зовнішнім ключем до products:
    -- кожен мікросервіс володіє своїми даними (Database per Service)
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE
) ENGINE=InnoDB;
