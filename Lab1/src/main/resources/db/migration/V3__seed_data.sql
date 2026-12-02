
-- Пользователи: клиент и курьер (курьер пригодится для отгрузки)
INSERT INTO users (email, full_name, role, password_hash) VALUES
    ('ivan@test.ru',    'Иван Петров',  'CUSTOMER', '1234'),
    ('maria@test.ru',   'Мария Сидорова', 'CUSTOMER', '1234'),
    ('courier@test.ru', 'Олег Курьеров',  'COURIER',  '1234');

-- Склады
INSERT INTO warehouses (name, address) VALUES
    ('Основной склад',    'СПб, ул. Складская, 1'),
    ('Склад-хаб Юг',      'СПб, Московское ш., 25');

-- Поставщики
INSERT INTO suppliers (name, contact_email) VALUES
    ('КофеТрейд',    'sales@coffeetrade.ru'),
    ('ТехноПоставка', 'info@technopostavka.ru');

-- Товары: уже созданный A-1 не трогаем, добавляем новые
INSERT INTO products (sku, name, price) VALUES
    ('B-2', 'Кофе зерновой',      850.00),
    ('C-3', 'Чай зелёный',        420.00),
    ('D-4', 'Кружка керамическая', 350.00),
    ('E-5', 'Термос 500мл',      1200.00),
    ('F-6', 'Фильтры для кофе',   190.00)
ON CONFLICT (sku) DO NOTHING;

-- Связки поставщик-товар
INSERT INTO supplier_products (supplier_id, product_id, supply_price, lead_time_days)
SELECT s.id, p.id, p.price * 0.6, 7
FROM suppliers s, products p
WHERE (s.name = 'КофеТрейд'     AND p.sku IN ('A-1', 'B-2', 'C-3'))
   OR (s.name = 'ТехноПоставка' AND p.sku IN ('D-4', 'E-5', 'F-6'))
ON CONFLICT DO NOTHING;

-- Остатки на складах: товар №1 уже на складе №1 (создан руками), добавляем остальное
INSERT INTO stock_items (product_id, warehouse_id, quantity, reserved)
SELECT p.id, w.id, v.qty, 0
FROM (VALUES
    ('B-2', 'Основной склад',  25),
    ('C-3', 'Основной склад',  40),
    ('D-4', 'Основной склад',  15),
    ('E-5', 'Склад-хаб Юг',     8),
    ('F-6', 'Склад-хаб Юг',   100)
) AS v(sku, wh_name, qty)
JOIN products   p ON p.sku  = v.sku
JOIN warehouses w ON w.name = v.wh_name
ON CONFLICT (product_id, warehouse_id) DO NOTHING;
