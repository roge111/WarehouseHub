# WarehouseHub — Lab 2 (microservices)

Декомпозиция монолита WarehouseHub (Lab 1) на микросервисы.
Проект — мульти-модульный Maven-проект (Kotlin, Java 21, Spring Boot 4.1.2,
Spring Cloud 2025.1.4).

## Архитектура

```
                    ┌──────────────────────────┐
   browser/curl ───▶│  gateway :8080           │  единая точка входа,
                    │  Spring Cloud Gateway    │  агрегированный Swagger
                    └────────────┬─────────────┘
                                 │ lb:// (Eureka)
      ┌──────────────┬───────────┼────────────┬───────────────┐
      ▼              ▼           ▼            ▼               ▼
 user-service   product-service inventory   order-service  shipment-service
 :8081          :8082           :8083        :8084          :8085
 MVC+JPA        WebFlux+R2DBC   MVC+JPA      MVC+JPA        WebFlux+JPA
 user_db        product_db      inventory_db order_db       shipment_db
      │              ▲             ▲             │  Feign        │ Feign
      │              │ Feign       │ Feign       └───┬───────────┘
      │              └─────────────┴─────────────────┘
      │
      └──────────▶ eureka-server :8761   ◀── config-server :8888 (native)
```

| Модуль | Стек | БД | Порт |
|---|---|---|---|
| `eureka-server` | Spring Cloud Netflix Eureka | — | 8761 |
| `config-server` | Spring Cloud Config (native) | — | 8888 |
| `gateway` | Spring Cloud Gateway (WebFlux) | — | 8080 |
| `user-service` | Web MVC + Spring Data JPA | `user_db` | 8081 |
| `product-service` | **WebFlux + Reactor + Spring Data R2DBC** | `product_db` | 8082 |
| `inventory-service` | Web MVC + Spring Data JPA + Feign | `inventory_db` | 8083 |
| `order-service` | Web MVC + JPA + Feign + **Resilience4j Circuit Breaker** | `order_db` | 8084 |
| `shipment-service` | **WebFlux + Reactor + Spring Data JPA** | `shipment_db` | 8085 |

Каждый сервис — отдельная база (database-per-service), структура создаётся
Flyway-миграциями (`src/main/resources/db/migration`). Enum'ы хранятся строками
(`@Enumerated(EnumType.STRING)` / `VARCHAR`).

## Как запустить

### Docker Compose (рекомендуется)

```bash
cd Lab2_1
docker compose up --build
```

Поднимается: Postgres (создаёт 5 БД через `postgres/init/01-create-databases.sql`),
Eureka, Config Server, Gateway и пять бизнес-сервисов.

Точки входа:

* Swagger (общий, через Gateway): <http://localhost:8080/swagger-ui.html>
* Eureka: <http://localhost:8761>
* Config Server: <http://localhost:8888/product-service/default>
* API через Gateway: `http://localhost:8080/api/...`

### Локальный запуск

Порядок: `postgres` → `eureka-server` → `config-server` → бизнес-сервисы → `gateway`.

```bash
mvn -q -DskipTests package
java -jar eureka-server/target/eureka-server-0.0.1-SNAPSHOT.jar
java -jar config-server/target/config-server-0.0.1-SNAPSHOT.jar
java -jar user-service/target/user-service-0.0.1-SNAPSHOT.jar
# ... остальные сервисы
```

### Переменные среды

| Переменная | Назначение | Значение по умолчанию |
|---|---|---|
| `SERVER_PORT` | порт сервиса | 8081–8085, 8080, 8761, 8888 |
| `EUREKA_URL` | адрес Eureka | `http://localhost:8761/eureka` |
| `CONFIG_SERVER_URL` | адрес Config Server | `http://localhost:8888` |
| `DB_URL` | JDBC URL сервиса | `jdbc:postgresql://localhost:5432/<db>` |
| `R2DBC_URL` | R2DBC URL (product-service) | `r2dbc:postgresql://localhost:5432/product_db` |
| `DB_USERNAME` / `DB_PASSWORD` | доступ к БД | `postgres` / `postgres` |

В `docker-compose.yml` значения задаются через `environment:`.

## Проверка API (через Gateway)

```bash
# каталог
curl -X POST http://localhost:8080/api/products \
  -H 'Content-Type: application/json' \
  -d '{"sku":"G-7","name":"Сироп","price":300.00}'

curl -i 'http://localhost:8080/api/products?page=0&size=10'   # X-Total-Count
curl -i 'http://localhost:8080/api/products/scroll?after=0&limit=10'  # бесконечная прокрутка, без total

# заказ (order -> product + inventory по Feign, с Circuit Breaker)
curl -X POST http://localhost:8080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"customerId":1,"items":[{"productId":1,"quantity":2}]}'

# отмена заказа (освобождает резервы)
curl -X POST http://localhost:8080/api/orders/1/cancel

# отгрузка
curl -X POST http://localhost:8080/api/shipments \
  -H 'Content-Type: application/json' -d '{"orderId":1,"courierId":3}'
curl -X PUT 'http://localhost:8080/api/shipments/1/status?status=IN_TRANSIT'
```

## Тесты

```bash
mvn test
```

Интеграционные тесты на `testcontainers` + `junit-jupiter-api`:

* `user-service` — CRUD, пагинация, валидация;
* `product-service` — R2DBC, Flyway, пагинация + заголовок, scroll;
* `inventory-service` — транзакционный `reserve`, отказ при нехватке остатка;
* `order-service` — расчёт суммы, пагинация, валидация (Feign-клиенты замоканы);
* `shipment-service` — создание и смена статусов (Reactor + JPA, Feign замокан).

Требуется запущенный Docker.

## Транзакции (обоснование)

Транзакции применяются там, где несколько таблиц меняются согласованно:

1. **`order-service.createOrder`** — запись `orders` + `order_items` должна быть
   атомарной. Межсервисные резервы вынесены в сагу (см. ниже): локальная
   транзакция заказа откатывается, если резерв не удался.
2. **`order-service.cancelOrder`** — смена статуса заказа и освобождение всех
   резервов; статус и резервы должны быть согласованы.
3. **`inventory-service.reserve/release/ship`** — read-modify-write по
   `stock_items` и запись аудита в `stock_movements` в одной транзакции, иначе
   остаток и история движений разойдутся.

## Распределённая транзакция → сага

В монолите «создать заказ + зарезервировать остатки» был один `@Transactional`.
В микросервисах единой транзакции нет. Реализована сага:

1. `order-service` вызывает `product-service` (цена/название) по Feign.
2. Затем `inventory-service.reserve` по Feign (локальная транзакция резерва).
3. Если любой следующий шаг падает — уже сделанные резервы компенсируются
   вызовом `inventory-service.release`, а транзакция заказа откатывается.
4. При отмене заказа резервы освобождаются.

## Circuit Breaker

`order-service` оборачивает Feign-вызовы (`product-service`, `inventory-service`)
в Spring Cloud CircuitBreaker (Resilience4j). Fallback-фабрики возвращают
человекочитаемую ошибку `503 Service Unavailable`, а не «висят» при недоступном
сервисе. Настройки (`slidingWindowSize`, `failureRateThreshold`,
`waitDurationInOpenState`, `TimeLimiter`) — в `config-server/.../order-service.yml`
и локальном `application.yml`.

## Соответствие требованиям Lab 2

* регистрация в **Eureka** — все бизнес-сервисы и gateway;
* конфигурация из **Config Server** — `spring.config.import=configserver:`;
* доступ через **Spring Gateway** — программные маршруты `lb://`;
* **Feign** — `inventory → product`, `order → product/inventory`, `shipment → order/user`;
* **Circuit Breaker** — `order-service` (Resilience4j + fallback);
* **Reactor + R2DBC** — `product-service`;
* **Reactor + JPA/JDBC** — `shipment-service`.

## Соответствие требованиям Lab 1

* REST CRUD основных сущностей, корректные HTTP-статусы (200/201/204/400/404/409/503);
* Spring Data JPA/JDBC (+ R2DBC в product-service);
* валидация на уровне DTO-контроллера и Entity;
* Flyway-миграции в каждом сервисе;
* интеграционные тесты Testcontainers + JUnit Jupiter;
* конфигурация через переменные среды (в т.ч. `environment:` в compose);
* сборка Docker и запуск через docker-compose, БД в Docker;
* пагинация `findAll` с лимитом ≤ 50, `X-Total-Count` в заголовке;
* бесконечная прокрутка без общего количества (`/api/products/scroll`, `/api/users/scroll`);
* транзакции на сложных операциях (см. выше);
* разделение Entity/DTO, слои controller/service/repository/model;
* enum'ы в БД строками;
* централизованный хендлинг исключений с читаемым телом;
* связи: `orders → order_items` (1:N), `supplier_products` (M:N + поля),
  `supplier_warehouses` (M:N);
* OpenAPI 3 / Swagger — общий UI на Gateway.
