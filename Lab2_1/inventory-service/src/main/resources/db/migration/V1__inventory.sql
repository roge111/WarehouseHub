-- Inventory schema owned by inventory-service (database inventory_db).
-- product_id / warehouse_id are logical references to product-service.

CREATE TABLE stock_items (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id BIGINT NOT NULL,
    warehouse_id BIGINT NOT NULL,
    quantity INT NOT NULL DEFAULT 0,
    reserved INT NOT NULL DEFAULT 0,
    UNIQUE (product_id, warehouse_id)
);

CREATE TABLE stock_movements (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    stock_item_id BIGINT NOT NULL REFERENCES stock_items(id),
    delta INT NOT NULL,
    reason VARCHAR(64) NOT NULL, -- ORDER_RESERVE, ORDER_RELEASE, ORDER_SHIP, SUPPLY, CANCEL, RETURN
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- seed mirrors product-service ids
INSERT INTO stock_items (product_id, warehouse_id, quantity, reserved) VALUES
    (1, 1, 100, 0),
    (2, 1,  25, 0),
    (3, 1,  40, 0),
    (4, 1,  15, 0),
    (5, 2,   8, 0),
    (6, 2, 100, 0);
