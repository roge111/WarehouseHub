# Отчёт по лабораторной работе №2

## «Декомпозиция WarehouseHub на микросервисы»

**Дата:** 03.12.2026  
**Проект:** WarehouseHub, каталог `Lab2_1`  
**Студент:** Батаргин Егор Александрович

---

## 1. Стек и версии

| Компонент | Версия / значение |
|---|---|
| Язык | Kotlin 2.3.21 |
| JVM | Java 21 (target), сборка и тесты на JDK 25.0.1 |
| Фреймворк | Spring Boot **4.1.2** |
| Spring Cloud | **2025.1.4** (release train) |
| Spring Cloud Gateway | 5.0.4 (управляется BOM) |
| Eureka | 5.0.3 (управляется BOM) |
| OpenFeign | 5.0.4 (управляется BOM) |
| Circuit Breaker | Spring Cloud CircuitBreaker + Resilience4j 5.0.3 |
| OpenAPI | springdoc **3.2.0** (MVC) и **3.0.3** (WebFlux) |
| СУБД | PostgreSQL **16** |
| Миграции | Flyway |
| Тесты | JUnit Jupiter + Testcontainers **1.21.4** |
| Сборка | Maven 3.9, Docker Compose v2 |

### 1.1. Отдельная находка: springdoc и зеркало Maven

В окружении настроено зеркало `mvn-mirror.gitverse.ru`. Для `springdoc`
метаданные и часть артефактов отстают: POM `springdoc-openapi-starter-webflux-ui:3.2.0`
на зеркале есть, а JAR — нет (404). Поэтому версии разведены:

* **MVC-сервисы** (`user`, `inventory`, `order`) — `springdoc-openapi-starter-webmvc-ui:3.2.0`;
* **WebFlux-сервисы** (`product`, `shipment`) и `gateway` — `springdoc-openapi-starter-webflux-ui:3.0.3`
  (последняя версия, у которой на зеркале реально есть JAR).

Это осознанное решение, а не опечатка: иначе сборка падает на разрешении
зависимостей. При переходе на другое зеркало версии можно выровнять.

---

## 2. Требования ЛР2 — таблица соответствия

| № | Требование | Статус | Где в проекте |
|---|---|---|---|
| 1 | Микросервисы регистрируются в **Eureka** | ✅ | `eureka-server/`; клиенты — `spring-cloud-starter-netflix-eureka-client` во всех бизнес-сервисах и `gateway`, настройка `eureka.client.service-url.defaultZone` |
| 2 | Микросервисы подтягивают конфигурацию из **Config-Server** | ✅ | `config-server/` (native, `src/main/resources/config/*.yml`); в каждом сервисе `spring.config.import=optional:configserver:${CONFIG_SERVER_URL}` |
| 3 | Микросервисы доступны через **Spring Gateway** | ✅ | `gateway/`, `GatewayRoutes.kt` — программные маршруты `lb://...`; единый вход `:8080` |
| 4 | Взаимодействие между микросервисами через **Feign Client** | ✅ | `inventory-service/client/ProductCatalogClient.kt`, `order-service/client/Clients.kt`, `shipment-service/client/Clients.kt` |
| 5 | Внедрён **Circuit Breaker** | ✅ | `order-service`: `ProductClientFallbackFactory`, `InventoryClientFallbackFactory`, `spring-cloud-starter-circuitbreaker-resilience4j`, настройки в `order-service.yml` |
| 6 | Минимум один сервис на **Reactor + R2DBC** | ✅ | `product-service/`: `spring-boot-starter-webflux` + `spring-boot-starter-data-r2dbc`, репозитории `ReactiveCrudRepository` |
| 7 | Минимум один сервис на **Reactor + Spring Data JPA/JDBC** | ✅ | `shipment-service/`: `ShipmentService` возвращает `Mono`/`Flux`, блокирующие JPA-вызовы — в `ShipmentBlockingOperations` на `Schedulers.boundedElastic()` |

### 2.1. Требования ЛР1 (сохранены)

| Требование | Статус | Где |
|---|---|---|
| REST CRUD основных сущностей | ✅ | контроллеры всех пяти сервисов |
| Корректные HTTP-статусы | ✅ | 200/201/204/400/404/409/502/503 |
| Spring Data JPA/JDBC | ✅ | user/inventory/order/shipment (+ R2DBC в product) |
| Валидация на контроллере и Entity | ✅ | `@Valid` на DTO + `@NotBlank/@Email/@Positive/@Min` на Entity |
| Flyway-миграции | ✅ | `src/main/resources/db/migration/V1__*.sql` в каждом сервисе |
| Интеграционные тесты Testcontainers + JUnit Jupiter | ✅ | 5 тестовых классов, 14 тестов (см. §7) |
| Переменные среды + `environment:` в compose | ✅ | `docker-compose.yml`, `application.yml` |
| Docker + docker-compose | ✅ | `Dockerfile`, `docker-compose.yml` |
| БД в Docker | ✅ | `postgres:16-alpine` |
| Пагинация `findAll` ≤ 50 | ✅ | `@Max(50)` + `coerceIn(1, 50)` |
| Бесконечная прокрутка без total | ✅ | `/api/products/scroll`, `/api/users/scroll` |
| Пагинация с total в заголовке | ✅ | `X-Total-Count` |
| Транзакции на сложных запросах (≥ 2) | ✅ | `createOrder`, `cancelOrder`, `reserve/release/ship` (см. §10) |
| Разделение Entity/DTO | ✅ | пакеты `entity`, `dto` |
| Чистая архитектура | ✅ | `controller/service/repository/entity/dto/exception/client` |
| Enum'ы строками | ✅ | `@Enumerated(EnumType.STRING)` |
| Обработка исключений | ✅ | `GlobalExceptionHandler` + `ErrorResponse` |
| Связи M:N, 1:N, M:N+поля | ✅ | `supplier_warehouses`, `orders→order_items`, `supplier_products` |
| OpenAPI 3 / Swagger | ✅ | общий UI на gateway |

---

## 3. Декомпозиция

### 3.1. Сервисы

| Микросервис | Bounded context | Сущности | Стиль | Порт |
|---|---|---|---|---|
| `user-service` | Пользователи | `users` | MVC + JPA | 8081 |
| `product-service` | Каталог | `products`, `suppliers`, `warehouses`, `supplier_products`, `supplier_warehouses` | WebFlux + R2DBC | 8082 |
| `inventory-service` | Остатки | `stock_items`, `stock_movements` | MVC + JPA | 8083 |
| `order-service` | Заказы | `orders`, `order_items` | MVC + JPA + Feign + CB | 8084 |
| `shipment-service` | Доставка | `shipments` | WebFlux + JPA | 8085 |
| `eureka-server` | Инфраструктура | — | Eureka Server | 8761 |
| `config-server` | Инфраструктура | — | Config Server (native) | 8888 |
| `gateway` | Инфраструктура | — | Spring Cloud Gateway | 8080 |

### 3.2. Обоснование границ

* **Каталог отделён от остатков.** Справочники меняются редко, остатки — часто
  и транзакционно.
* **Заказы отделены от остатков.** Заказ — бизнес-процесс, остаток — ресурс;
  связь через сагу `reserve`/`release`, а не через общую БД.
* **Доставка отделена.** Свой жизненный цикл статусов и временные метки.
* **Пользователи отделены.** Простой CRUD-справочник для нескольких сервисов.

### 3.3. Почему такие стеки

* `product-service` — чистый CRUD без кросс-сервисных транзакций, идеален для
  полностью реактивного стека R2DBC.
* `inventory-service` — read-modify-write остатка + аудит; блокирующая
  JPA-транзакция проще и надёжнее.
* `order-service` — транзакционные заказы, блокирующий Feign, здесь же
  логичное место для Circuit Breaker на стороне вызывающего.
* `shipment-service` — закрывает требование Reactor + JPA: реактивный API,
  блокирующая JPA на `boundedElastic`.

---

## 4. Архитектура

### 4.1. Компонентная схема

```mermaid
flowchart TD
    Client[Клиент / Swagger UI] --> GW[gateway :8080]
    GW -->|lb://user-service| US[user-service :8081]
    GW -->|lb://product-service| PS[product-service :8082]
    GW -->|lb://inventory-service| IS[inventory-service :8083]
    GW -->|lb://order-service| OS[order-service :8084]
    GW -->|lb://shipment-service| SS[shipment-service :8085]

    US --> UDB[(user_db)]
    PS --> PDB[(product_db)]
    IS --> IDB[(inventory_db)]
    OS --> ODB[(order_db)]
    SS --> SDB[(shipment_db)]

    US -. регистрация .-> EU[eureka-server :8761]
    PS -. регистрация .-> EU
    IS -. регистрация .-> EU
    OS -. регистрация .-> EU
    SS -. регистрация .-> EU
    GW -. регистрация .-> EU

    US -. конфиг .-> CS[config-server :8888]
    PS -. конфиг .-> CS
    IS -. конфиг .-> CS
    OS -. конфиг .-> CS
    SS -. конфиг .-> CS
    GW -. конфиг .-> CS

    IS -->|Feign: продукт/склад| PS
    OS -->|Feign: цена/название| PS
    OS -->|Feign: reserve/release| IS
    SS -->|Feign: заказ| OS
    SS -->|Feign: курьер| US
```

### 4.2. Создание заказа (сага)

```mermaid
sequenceDiagram
    autonumber
    participant C as Клиент
    participant G as Gateway
    participant O as order-service
    participant P as product-service
    participant I as inventory-service

    C->>G: POST /api/orders
    G->>O: lb://order-service
    loop по каждой позиции
        O->>P: GET /api/products/{id} (Feign)
        P-->>O: цена, название
        O->>I: POST /api/stock/reserve (Feign)
        I-->>O: stockItemId, reserved
    end
    alt все резервы успешны
        O->>O: save(orders + order_items) @Transactional
        O-->>C: 201 Created
    else ошибка
        O->>I: POST /api/stock/release для уже зарезервированных
        O-->>C: 400/404/503 + ErrorResponse
    end
```

---

## 5. Инфраструктура

### 5.1. Eureka

* `eureka-server`, порт 8761, `@EnableEurekaServer`.
* Не регистрирует себя (`register-with-eureka=false`), самосохранение выключено.
* Клиенты — все бизнес-сервисы и gateway.

### 5.2. Config Server

* `config-server`, порт 8888, `@EnableConfigServer`, режим `native`.
* Конфиги: `config-server/src/main/resources/config/*.yml`.
* Клиенты: `spring.config.import=optional:configserver:${CONFIG_SERVER_URL}`.

**Важно про `optional:`.** Префикс `optional:` означает, что при недоступном
Config Server сервис **деградирует на локальный `application.yml`**, а не падает.
Это плюс (устойчивость локального запуска и тестов), но и риск: сервис может
стартовать со «старыми» локальными настройками, и расхождение с центральным
конфигом не заметно сразу. Для production лучше убрать `optional:` и включить
`fail-fast`, чтобы конфигурация была строго обязательной.

### 5.3. Gateway

* Программные маршруты (`RouteLocatorBuilder`) на `lb://...`.
* Агрегированный Swagger: `/user-service/v3/api-docs`, `/product-service/v3/api-docs`
  и т. д.; UI — `http://localhost:8080/swagger-ui.html`.
* Единая точка входа, порт 8080.

### 5.4. Docker

* `Dockerfile`: стадия `build` собирает все модули Maven, runtime-стадия
  содержит все jar и запускает нужный по `command`.
* `docker-compose.yml`: Postgres + Eureka + Config + Gateway + 5 сервисов.
* `.dockerignore` исключает `target`, `.git`, логи и документацию.

---

## 6. Модель данных и получение URL БД

### 6.1. Схемы

* `user_db.users` (`role` — enum-строка).
* `product_db.products/suppliers/warehouses/supplier_products/supplier_warehouses`.
* `inventory_db.stock_items/stock_movements` (`reason` — enum-строка).
* `order_db.orders/order_items` (`status` — enum-строка, `orders→order_items` 1:N).
* `shipment_db.shipments` (`status` — enum-строка).

Полные DDL — в `db/migration/V1__*.sql` каждого сервиса.

### 6.2. Как сервисы получают URL своей БД

В `docker-compose.yml` у каждого сервиса заданы переменные:

```yaml
environment:
  DB_URL: jdbc:postgresql://postgres:5432/order_db
  DB_USERNAME: postgres
  DB_PASSWORD: postgres
```

В `application.yml` / конфиге Config Server они читаются с дефолтом:

```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/order_db}
    username: ${DB_USERNAME:postgres}
    password: ${DB_PASSWORD:postgres}
```

Для `product-service` дополнительно:

```yaml
spring:
  r2dbc:
    url: ${R2DBC_URL:r2dbc:postgresql://localhost:5432/product_db}
  flyway:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/product_db}
```

Важно: Flyway в `product-service` использует **собственный JDBC URL**
(`spring.flyway.url`), потому что при наличии R2DBC JDBC `DataSource` не
создаётся автоматически. Без этого миграции не применялись (проверено и
исправлено в ходе работы).

### 6.3. Логические связи

Межсервисные ссылки — обычные ID без FK между БД: `customer_id`, `product_id`,
`warehouse_id`, `order_id`, `courier_id`, `stock_item_id`. Целостность
обеспечивается на уровне сервисов (Feign-валидация) и саги.

---

## 7. Тестирование — фактические результаты

Команда:

```bash
mvn test
```

Результат: **14 тестов, 0 падений, 0 ошибок** (exit code 0). Цифры сняты из
`surefire-reports`:

| Сервис | Тестов | Время класса | Что проверяется |
|---|---:|---:|---|
| `user-service` | 3 | 9.714 с | создание/чтение, пагинация с `X-Total-Count`, невалидный email |
| `product-service` | 3 | 8.325 с | R2DBC + Flyway, создание товара, пагинация, scroll с `X-Next-After` |
| `inventory-service` | 3 | 9.471 с | транзакционный `reserve`, отказ при нехватке, пагинация |
| `order-service` | 3 | 11.13 с | расчёт суммы, пагинация, валидация пустых позиций (Feign замокан) |
| `shipment-service` | 2 | 9.272 с | создание, `IN_TRANSIT → DELIVERED`, пагинация (Feign замокан) |
| **Итого** | **14** | **≈ 47.9 с** (сумма классов) | |

Дополнительно:

* `mvn -q -DskipTests package` — успешная сборка всех 8 модулей;
* тесты используют Testcontainers (`postgres:16`), то есть реальную БД;
* Feign-клиенты в order/shipment заменены `@Primary`-stub-бинами, поэтому
  тесты не зависят от Eureka и соседних сервисов;
* у Feign-клиентов выставлен `primary = false`, чтобы не было конфликта
  «двух primary» со stub-бинами.

---

## 8. Запуск и ручная проверка

### 8.1. Запуск

```bash
cd Lab2_1
docker compose up --build -d
```

Проверка готовности:

```bash
curl -s http://localhost:8761/actuator/health
curl -s http://localhost:8888/actuator/health
curl -i http://localhost:8080/api/products?page=0&size=5
```

Swagger: <http://localhost:8080/swagger-ui.html>.

### 8.2. Сценарий 1 — сквозной «заказ → резерв → отгрузка» через Gateway

Все запросы идут **только через gateway (8080)**, не напрямую в сервисы.

**Шаг 1. Создать заказ.**

```bash
curl -i -X POST http://localhost:8080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"customerId":1,"items":[{"productId":1,"quantity":2}]}'
```

Ожидаемо:

```http
HTTP/1.1 201 Created
Content-Type: application/json

{
  "id": 1,
  "customerId": 1,
  "status": "CREATED",
  "totalAmount": 2000.00,
  "items": [
    {"id": 1, "productId": 1, "productName": "Кофе в зёрнах", "quantity": 2, "priceAtOrder": 1000.00}
  ]
}
```

`order-service` по Feign получил цену из `product-service` и зарезервировал
остаток в `inventory-service`; `totalAmount = 2 × 1000.00`.

**Шаг 2. Проверить резерв.**

```bash
curl -i http://localhost:8080/api/stock-items/1
```

Ожидаемо: `quantity` не изменился, `reserved` увеличился на 2.

**Шаг 3. Создать отгрузку.**

```bash
curl -i -X POST http://localhost:8080/api/shipments \
  -H 'Content-Type: application/json' \
  -d '{"orderId":1,"courierId":3}'
```

Ожидаемо: `201 Created`, `status: "PENDING"`. `shipment-service` по Feign
проверил заказ в `order-service` и роль курьера в `user-service`.

**Шаг 4. Провести отгрузку по статусам.**

```bash
curl -i -X PUT 'http://localhost:8080/api/shipments/1/status?status=IN_TRANSIT'
curl -i -X PUT 'http://localhost:8080/api/shipments/1/status?status=DELIVERED'
```

Ожидаемо: `200 OK`, при `IN_TRANSIT` заполняется `dispatchedAt`, при
`DELIVERED` — `deliveredAt`.

**Шаг 5 (опционально). Списать остаток.**

```bash
curl -i -X POST http://localhost:8080/api/stock/ship \
  -H 'Content-Type: application/json' \
  -d '{"stockItemId":1,"quantity":2}'
```

Ожидаемо: `quantity` и `reserved` уменьшились на 2; в `stock_movements`
появилась запись с `reason = ORDER_SHIP`.

### 8.3. Сценарий 2 — отказоустойчивость (Circuit Breaker)

Цель — доказать, что при недоступности `inventory-service` заказ не «висит»,
а быстро возвращает `503` с fallback-текстом.

**Шаг 1. Погасить inventory-service.**

```bash
docker compose stop inventory-service
```

**Шаг 2. Отправить заказ через Gateway.**

```bash
curl -i -X POST http://localhost:8080/api/orders \
  -H 'Content-Type: application/json' \
  -d '{"customerId":1,"items":[{"productId":1,"quantity":2}]}'
```

Ожидаемо (ответ приходит быстро, не более ~4 с из-за `TimeLimiter`):

```http
HTTP/1.1 503 Service Unavailable
Content-Type: application/json

{
  "timestamp": "2026-12-03T...",
  "status": 503,
  "error": "Сервис временно недоступен",
  "message": "Сервис остатков временно недоступен (товар 1): ...",
  "path": "/api/orders"
}
```

Это результат работы `InventoryClientFallbackFactory` и Resilience4j:
вызов Feign не проходит, Circuit Breaker вызывает fallback, fallback бросает
`ServiceUnavailableException`, глобальный обработчик отдаёт `503`.

**Шаг 3. Поднять inventory-service обратно.**

```bash
docker compose start inventory-service
sleep 15   # ожидание регистрации в Eureka
```

Повторить шаг 2 — снова `201 Created`.

**Шаг 4 (диагностика).**

```bash
docker compose logs -f order-service
```

В логах видно срабатывание fallback и открытие Circuit Breaker.

---

## 9. Feign-взаимодействие

| Вызывающий | Клиент | Целевой сервис | Назначение |
|---|---|---|---|
| inventory-service | `ProductCatalogClient` | product-service | проверка товара и склада |
| order-service | `ProductClient` | product-service | цена и название |
| order-service | `InventoryClient` | inventory-service | `reserve`/`release` |
| shipment-service | `OrderClient` | order-service | проверка заказа |
| shipment-service | `UserClient` | user-service | проверка роли `COURIER` |

Контракты — DTO (`ProductDto`, `WarehouseDto`, `OrderDto`, `UserDto`,
`ReserveRequest`, `ReleaseRequest`, `StockOperationResult`). Адреса резолвятся
через Eureka (`lb`), host/port не захардкожены.

---

## 10. Транзакции и сага

### 10.1. Почему сага

Данные в разных БД, поэтому ACID-транзакция через сервисы невозможна без
XA/2PC. Реализована сага с компенсацией: при ошибке уже сделанные резервы
освобождаются, локальная транзакция заказа откатывается.

### 10.2. Где нужны транзакции (минимум два запроса)

| № | Операция | Что меняется | Почему транзакция |
|---|---|---|---|
| 1 | `order-service.createOrder` | `orders` + `order_items` | заказ без позиций / позиции без заказа — неконсистентно |
| 2 | `order-service.cancelOrder` | статус + освобождение резервов | статус `CANCELLED` и резервы должны соответствовать |
| 3 | `inventory-service.reserve` | `stock_items` + `stock_movements` | остаток и аудит движения — атомарно |
| 4 | `inventory-service.release` | `stock_items` + `stock_movements` | то же |
| 5 | `inventory-service.ship` | `quantity`, `reserved`, `stock_movements` | списание и история не должны разойтись |

Без транзакций возможны «фантомные» резервы, отрицательные остатки и
рассинхронизация истории.

### 10.3. Компенсация

`OrderService.createOrder` запоминает успешные `ReleaseRequest(stockItemId, qty)`.
При исключении вызывает `release` для каждого, логирует неудачи компенсации и
пробрасывает исходное исключение. `cancelOrder` освобождает резервы по
сохранённым `stockItemId` из `order_items`.

---

## 11. Circuit Breaker — детали

* Включён в `order-service`: `spring.cloud.openfeign.circuitbreaker.enabled=true`.
* Fallback-фабрики: `ProductClientFallbackFactory`, `InventoryClientFallbackFactory`.
* Настройки: `slidingWindowSize=10`, `failureRateThreshold=50`,
  `waitDurationInOpenState=10s`, `permittedNumberOfCallsInHalfOpenState=3`,
  `TimeLimiter.timeoutDuration=4s`.
* В `inventory-service` Circuit Breaker намеренно не включён: там Feign нужен
  для валидации справочников, и важно сохранять `404`, а не превращать
  «товар не найден» в `503`.
* `@FeignClient(primary = false)` — чтобы stub-бины в тестах однозначно
  побеждали Feign-прокси.

---

## 12. Пагинация, прокрутка, заголовки

* Все `findAll` ограничены `size ≤ 50` (`@Max(50)` + `coerceIn`).
* Пагинированные ответы — `PageResponse` + заголовок **`X-Total-Count`**.
* Бесконечная прокрутка без total: `/api/products/scroll?after&limit`
  (`X-Next-After`), `/api/users/scroll?after&limit`.
* В `product-service` пагинация вручную на R2DBC (`LIMIT/OFFSET` + `count()`),
  в JPA-сервисах — `Pageable`.

---

## 13. Валидация и ошибки

* DTO: `@NotBlank`, `@Email`, `@NotNull`, `@Positive`, `@PositiveOrZero`.
* Entity: те же ограничения на полях сущностей.
* Параметры: `@Min`, `@Max`, `@Positive` на `page/size/limit/quantity`.
* `GlobalExceptionHandler` в каждом сервисе отдаёт `ErrorResponse`
  (`timestamp`, `status`, `error`, `message`, `path`, `fieldErrors`):
  * 400 — валидация/нечитаемое тело/некорректные параметры;
  * 404 — `NotFoundException`;
  * 409 — `DataIntegrityViolationException`;
  * 502 — `FeignException` (inventory/shipment);
  * 503 — `ServiceUnavailableException` (fallback CB);
  * 500 — прочее (стектрейс только в лог).

---

## 14. Enum'ы в БД

`UserRole`, `OrderStatus`, `ShipmentStatus`, `MovementReason` — все
`@Enumerated(EnumType.STRING)`, колонки `VARCHAR`. В JSON — строки.

---

## 15. OpenAPI / Swagger

* Каждый сервис отдаёт `/v3/api-docs`.
* Gateway агрегирует спецификации и предоставляет общий UI:
  `http://localhost:8080/swagger-ui.html`.
* Версии springdoc разведены из-за зеркала (см. §1.1).

---

## 16. Git-история

Коммиты по модулям (ветка `main`):

| Хеш | Коммит |
|---|---|
| `a2ab038` | `chore(lab2): multi-module skeleton, docker-compose and postgres init` |
| `11461f1` | `feat(infra): eureka-server, config-server (native) and gateway with aggregated Swagger` |
| `5b2bcde` | `feat(user-service): user CRUD, Flyway migration and Testcontainers test` |
| `01f759a` | `feat(product-service): WebFlux + R2DBC catalog with M:N relations and scroll` |
| `c080a68` | `feat(inventory-service): stock operations, reserve/release/ship transactions and Feign` |
| `3c947c5` | `feat(order-service): order saga, Feign clients and Resilience4j circuit breaker` |
| `29942bd` | `feat(shipment-service): Reactor + JPA shipment lifecycle` |
| _(текущий)_ | `docs(lab2): README and detailed report` |

---

## 17. Ограничения и направления развития

1. **Сага без координатора.** Компенсация синхронная, без outbox/idempotency.
   При падении процесса между `reserve` и `release` возможен «зависший» резерв.
2. **CB и бизнес-ошибки.** В order-service fallback срабатывает на любую ошибку
   Feign, включая 404; для тонкой настройки нужен `ignoreExceptions`.
3. **Дублирование конфигурации.** Настройки есть локально и в Config Server —
   для устойчивости; в production лучше оставить один источник.
4. **Один инстанс Postgres.** Логически database-per-service, физически один
   сервер; для production — отдельные инстансы.
5. **Нет аутентификации/авторизации** — вне рамок ЛР.
6. **Ограниченная наблюдаемость.** Есть actuator/health, нет distributed
   tracing и централизованных логов.
7. **Тесты мокают Feign.** Сквозной сетевой сценарий проверяется вручную
   (§8), а не автотестом; для автоматизации нужен WireMock или поднятые
   сервисы.

---

## 18. Заключение

Монолит WarehouseHub декомпозирован на пять бизнес-микросервисов и три
инфраструктурных компонента. Реализованы все семь требований ЛР2: Eureka,
Config Server, Gateway, Feign, Circuit Breaker, Reactor + R2DBC, Reactor + JPA.
Сохранены требования ЛР1: REST CRUD, валидация, Flyway, Testcontainers,
пагинация ≤ 50, прокрутка без total, `X-Total-Count`, транзакции, DTO,
enum-as-string, обработка ошибок и общий Swagger.

Проект собирается (`mvn package`), проходит **14 интеграционных тестов**
(`mvn test`), а также готов к запуску через `docker compose up --build`.
