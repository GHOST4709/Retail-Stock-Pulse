CREATE DATABASE IF NOT EXISTS retail_stock_pulse;
USE retail_stock_pulse;

CREATE TABLE IF NOT EXISTS category (
    category_id INT AUTO_INCREMENT PRIMARY KEY,
    category_name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS product (
    sku VARCHAR(64) PRIMARY KEY,
    product_name VARCHAR(150) NOT NULL,
    category_id INT NOT NULL,
    selling_price DECIMAL(12, 2) NOT NULL CHECK (selling_price > 0),
    current_stock INT NOT NULL DEFAULT 0 CHECK (current_stock >= 0),
    reorder_level INT NOT NULL DEFAULT 0 CHECK (reorder_level >= 0),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category(category_id)
);

CREATE TABLE IF NOT EXISTS purchase_receipt (
    receipt_id INT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(64) NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    purchase_date DATE NOT NULL,
    CONSTRAINT fk_purchase_product FOREIGN KEY (sku) REFERENCES product(sku)
);

CREATE TABLE IF NOT EXISTS sale_transaction (
    sale_id INT AUTO_INCREMENT PRIMARY KEY,
    sku VARCHAR(64) NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    selling_price DECIMAL(12, 2) NOT NULL CHECK (selling_price > 0),
    sale_date DATE NOT NULL,
    CONSTRAINT fk_sale_product FOREIGN KEY (sku) REFERENCES product(sku)
);

INSERT IGNORE INTO category (category_name) VALUES
    ('Beverages'),
    ('Bakery'),
    ('Dairy'),
    ('Household'),
    ('Personal Care'),
    ('Produce');
