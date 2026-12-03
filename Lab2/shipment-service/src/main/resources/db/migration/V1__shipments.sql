-- Shipment schema owned by shipment-service (database shipment_db).
-- order_id / courier_id are logical references to order-service and user-service.

CREATE TABLE shipments (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id BIGINT NOT NULL UNIQUE,
    courier_id BIGINT,
    status VARCHAR(32) NOT NULL, -- PENDING, IN_TRANSIT, DELIVERED
    dispatched_at TIMESTAMP,
    delivered_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
