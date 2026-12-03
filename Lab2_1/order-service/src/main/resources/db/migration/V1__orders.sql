-- Order schema owned by order-service (database order_db).
-- customer_id / product_id are logical references to user-service and product-service.

CREATE TABLE orders (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL, -- CREATED, PAID, SHIPPED, DELIVERED, CANCELLED
    total_amount NUMERIC(12,2) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE order_items (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(255),
    stock_item_id BIGINT,
    quantity INT NOT NULL,
    price_at_order NUMERIC(12,2) NOT NULL
);
