CREATE TABLE supplier_warehouses (
    supplier_id  BIGINT NOT NULL REFERENCES suppliers(id),
    warehouse_id BIGINT NOT NULL REFERENCES warehouses(id),
    PRIMARY KEY (supplier_id, warehouse_id)
);

-- сид: первый поставщик снабжает оба склада
INSERT INTO supplier_warehouses (supplier_id, warehouse_id)
SELECT s.id, w.id FROM suppliers s CROSS JOIN warehouses w WHERE s.id = 1;
