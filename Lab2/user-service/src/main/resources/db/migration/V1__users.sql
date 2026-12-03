CREATE TABLE users (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL, -- CUSTOMER, COURIER, ADMIN
    password_hash VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO users (email, full_name, role, password_hash) VALUES
    ('ivan@test.ru',    'Иван Петров',    'CUSTOMER', '1234'),
    ('maria@test.ru',   'Мария Сидорова', 'CUSTOMER', '1234'),
    ('courier@test.ru', 'Олег Курьеров',  'COURIER',  '1234');
