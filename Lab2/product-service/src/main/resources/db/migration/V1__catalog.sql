-- Catalog schema owned by product-service (database product_db).

CREATE TABLE products (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    price NUMERIC(12,2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE suppliers (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    contact_email VARCHAR(255)
);

CREATE TABLE warehouses (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    address VARCHAR(512) NOT NULL
);

-- Many-to-Many with extra columns.
CREATE TABLE supplier_products (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    supplier_id BIGINT NOT NULL REFERENCES suppliers(id),
    product_id BIGINT NOT NULL REFERENCES products(id),
    supply_price NUMERIC(12,2) NOT NULL,
    lead_time_days INT,
    UNIQUE (supplier_id, product_id)
);

-- Plain Many-to-Many.
CREATE TABLE supplier_warehouses (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    supplier_id BIGINT NOT NULL REFERENCES suppliers(id),
    warehouse_id BIGINT NOT NULL REFERENCES warehouses(id),
    UNIQUE (supplier_id, warehouse_id)
);

-- ---------- seed ----------
INSERT INTO products (sku, name, price) VALUES
    ('A-1', 'Кофе в зёрнах',       1000.00),
    ('B-2', 'Кофе зерновой',        850.00),
    ('C-3', 'Чай зелёный',          420.00),
    ('D-4', 'Кружка керамическая',  350.00),
    ('E-5', 'Термос 500мл',        1200.00),
    ('F-6', 'Фильтры для кофе',     190.00);

INSERT INTO suppliers (name, contact_email) VALUES
    ('КофеТрейд',     'sales@coffeetrade.ru'),
    ('ТехноПоставка', 'info@technopostavka.ru');

INSERT INTO warehouses (name, address) VALUES
    ('Основной склад', 'СПб, ул. Складская, 1'),
    ('Склад-хаб Юг',   'СПб, Московское ш., 25');

INSERT INTO supplier_products (supplier_id, product_id, supply_price, lead_time_days)
SELECT s.id, p.id, p.price * 0.6, 7
FROM suppliers s, products p
WHERE (s.name = 'КофеТрейд'     AND p.sku IN ('A-1', 'B-2', 'C-3'))
   OR (s.name = 'ТехноПоставка' AND p.sku IN ('D-4', 'E-5', 'F-6'));

INSERT INTO supplier_warehouses (supplier_id, warehouse_id)
SELECT s.id, w.id FROM suppliers s CROSS JOIN warehouses w WHERE s.name = 'КофеТрейд';
