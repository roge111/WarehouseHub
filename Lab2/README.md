# WarehouseHub — складской учёт с доставкой

Выполнил: Батаргин Егор Александрович

## Описание

WarehouseHub — монолитное Spring Boot-приложение на Kotlin для складского учёта с доставкой. Система описывает полный цикл «заказ → резерв на складе → отгрузка курьером → доставка» с учётом остатков и историей движений товара.

На текущем этапе реализованы **слой сущностей (JPA), слой репозиториев (Spring Data JPA), слой сервисов (бизнес-логика), DTO с валидацией и миграции БД (Flyway)**. REST-контроллеры (`@RestController`) в проекте пока отсутствуют — HTTP-слой ещё не реализован, поэтому API, описанные на UseCase-диаграмме, пока не подключены к коду.

Цель: автоматизировать полный цикл «заказ → резерв на складе → отгрузка курьером → доставка», с корректным учётом остатков и историей движений товара.


Полный отчет по работе лежит в папке `docs`. Отчеты в формате `.docx` и `.md`

## Роли

`Customer (клиент)` — покупатель. Просматривает каталог, оформляет/отменяет заказы, отслеживает доставку.

`Courier (курьер / worker)` — сотрудник доставки. Просматривает назначенные отгрузки, отгружает заказы, подтверждает доставку.

`Warehouse Admin (администратор)` — сотрудник склада. Управляет товарами, складами, поставщиками, принимает товар, смотрит остатки.

## Технологический стек

| Компонент | Версия / реализация |
|---|---|
| Язык | Kotlin 2.3.21 |
| JDK | Java 21 |
| Фреймворк | Spring Boot 4.1.2 |
| Web | Spring Web MVC (`spring-boot-starter-webmvc`) |
| ORM | Spring Data JPA / Hibernate |
| Миграции | Flyway (`spring-boot-starter-flyway`, `flyway-database-postgresql`) |
| Валидация | Jakarta Bean Validation (`spring-boot-starter-validation`) |
| БД | PostgreSQL 16 (Docker) |
| Сборка | Maven (`mvnw`) |
| Сериализация | Jackson + `jackson-module-kotlin` |

## Структура проекта относительно корня

```text
WarehouseHub/
├── .gitattributes
├── .gitignore
├── .mvn/                                  # Maven Wrapper
├── mvnw
├── mvnw.cmd
├── pom.xml                                # Конфигурация Maven, зависимости, Kotlin-плагины
├── docker-compose.yml                     # PostgreSQL 16 для локального запуска
├── README.md
├── DB_diagram/
│   ├── diagram_db.pml                     # Исходник ER-диаграммы (PlantUML)
│   └── WarehouseHub_ER.png                # Изображение ER-диаграммы
├── UseCase/
│   ├── UseCaseDiagram.puml                # Исходник UseCase-диаграммы
│   └── WarehouseHub_UseCase_Simple_API_DB.png
└── src/
    ├── main/
    │   ├── kotlin/ru/itmo/warehousehub/
    │   │   ├── WarehousehubApplication.kt # Точка входа Spring Boot
    │   │   ├── dto/                       # Request/Response-модели с валидацией
    │   │   ├── entity/                    # JPA-сущности
    │   │   ├── repository/                # Spring Data JPA репозитории
    │   │   └── service/                   # Сервисный слой (бизнес-логика)
    │   └── resources/
    │       ├── application.yml            # Конфигурация приложения и datasource
    │       └── db/migration/
    │           ├── V1__warehouse_hub.sql
    │           └── V2__fix_supplier_products_pk.sql
    └── test/
        └── kotlin/ru/itmo/warehousehub/
            └── WarehousehubApplicationTests.kt
```

### Пакеты исходного кода

| Путь | Назначение |
|---|---|
| [`src/main/kotlin/ru/itmo/warehousehub/WarehousehubApplication.kt`](src/main/kotlin/ru/itmo/warehousehub/WarehousehubApplication.kt:1) | Точка входа, `@SpringBootApplication` |
| [`src/main/kotlin/ru/itmo/warehousehub/entity/`](src/main/kotlin/ru/itmo/warehousehub/entity) | JPA-сущности (таблицы БД) |
| [`src/main/kotlin/ru/itmo/warehousehub/repository/`](src/main/kotlin/ru/itmo/warehousehub/repository) | Интерфейсы `JpaRepository` для доступа к данным |
| [`src/main/kotlin/ru/itmo/warehousehub/service/`](src/main/kotlin/ru/itmo/warehousehub/service) | Сервисы с бизнес-логикой |
| [`src/main/kotlin/ru/itmo/warehousehub/dto/`](src/main/kotlin/ru/itmo/warehousehub/dto) | DTO запросов и ответов с аннотациями валидации |
| [`src/main/resources/db/migration/`](src/main/resources/db/migration) | Flyway-миграции схемы БД |
| [`src/test/kotlin/ru/itmo/warehousehub/`](src/test/kotlin/ru/itmo/warehousehub) | Тесты (сейчас только проверка загрузки контекста) |

## Модель данных

### Сущности

| Сущность | Таблица | Ключевые поля | Связи |
|---|---|---|---|
| [`User`](src/main/kotlin/ru/itmo/warehousehub/entity/User.kt:9) | `users` | `id`, `email` (unique), `fullName`, `role`, `passwordHash`, `createdAt` | — |
| [`Warehouse`](src/main/kotlin/ru/itmo/warehousehub/entity/Warehouse.kt:8) | `warehouses` | `id`, `name`, `address` | `OneToMany → StockItem` |
| [`Supplier`](src/main/kotlin/ru/itmo/warehousehub/entity/Supplier.kt:9) | `suppliers` | `id`, `name`, `contactEmail` | — |
| [`Product`](src/main/kotlin/ru/itmo/warehousehub/entity/Product.kt:9) | `products` | `id`, `sku` (unique), `name`, `price`, `createdAt` | `OneToMany → StockItem` |
| [`SupplierProduct`](src/main/kotlin/ru/itmo/warehousehub/entity/SupplerProduct.kt:6) | `supplier_products` | `id`, `supplyPrice`, `leadTimeDays` | `ManyToOne → Supplier`, `ManyToOne → Product` |
| [`StockItem`](src/main/kotlin/ru/itmo/warehousehub/entity/StockItem.kt:5) | `stock_items` | `id`, `quantity`, `reserved`, `UNIQUE(product_id, warehouse_id)` | `ManyToOne → Product`, `ManyToOne → Warehouse` |
| [`Order`](src/main/kotlin/ru/itmo/warehousehub/entity/Order.kt:7) | `orders` | `id`, `status`, `totalAmount`, `createdAt` | `ManyToOne → User (customer)`, `OneToMany → OrderItem` (cascade, orphanRemoval) |
| [`OrderItem`](src/main/kotlin/ru/itmo/warehousehub/entity/OrderItem.kt:7) | `order_items` | `id`, `quantity`, `priceAtOrder` | `ManyToOne → Order`, `ManyToOne → Product` |
| [`Shipment`](src/main/kotlin/ru/itmo/warehousehub/entity/Shipment.kt:6) | `shipments` | `id`, `status`, `dispatchedAt`, `deliveredAt` | `OneToOne → Order`, `ManyToOne → User (courier)` |
| [`StockMovement`](src/main/kotlin/ru/itmo/warehousehub/entity/StockMovement.kt:6) | `stock_movements` | `id`, `delta`, `reason`, `createdAt` | `ManyToOne → StockItem` |

### Допустимые значения статусов

- `users.role`: `CUSTOMER`, `COURIER`, `ADMIN`
- `orders.status`: `CREATED`, `PAID`, `SHIPPED`, `DELIVERED`, `CANCELLED`
- `shipments.status`: `PENDING`, `IN_TRANSIT`, `DELIVERED`, `FAILED`
- `stock_movements.reason`: `ORDER_RESERVE`, `ORDER_SHIP`, `SUPPLY`, `CANCEL`, `RETURN`

### Миграции Flyway

- [`V1__warehouse_hub.sql`](src/main/resources/db/migration/V1__warehouse_hub.sql:1) — создание всех таблиц, внешних ключей и ограничений.
- [`V2__fix_supplier_products_pk.sql`](src/main/resources/db/migration/V2__fix_supplier_products_pk.sql:1) — замена составного первичного ключа `supplier_products` на суррогатный `id` (`GENERATED ALWAYS AS IDENTITY`) в соответствии с сущностью `SupplierProduct`.

ER-диаграмма: [`DB_diagram/WarehouseHub_ER.png`](DB_diagram/WarehouseHub_ER.png), исходник — [`DB_diagram/diagram_db.pml`](DB_diagram/diagram_db.pml).

## Слой репозиториев

Все репозитории — простые интерфейсы `JpaRepository<Entity, Long>` без кастомных методов:

`OrderRepository`, `OrderItemRepository`, `ProductRepository`, `ShipmentRepository`, `StockItemRepository`, `StockMovementRepository`, `SupplierProductRepository`, `SupplierRepository`, `UserRepository`, `WarehouseRepository` (объявлен в файле [`WarehousRepository.kt`](src/main/kotlin/ru/itmo/warehousehub/repository/WarehousRepository.kt:6)).

## Сервисный слой (текущие возможности)

| Сервис | Методы |
|---|---|
| [`UserService`](src/main/kotlin/ru/itmo/warehousehub/service/UserService.kt:7) | `getAllUsers`, `createUser` (запрет заданного ID), `updateRole`, `deleteUser` |
| [`ProductService`](src/main/kotlin/ru/itmo/warehousehub/service/ProductService.kt:7) | `getAllProducts`, `createProduct`, `deleteProduct` |
| [`WarehouseService`](src/main/kotlin/ru/itmo/warehousehub/service/WarehouseService.kt:7) | `getAllWarehouses`, `createWarehouse`, `updateWarehouse`, `deleteWarehouse` |
| [`SupplierService`](src/main/kotlin/ru/itmo/warehousehub/service/SupplierService.kt:7) | `getAllSuppliers`, `createSupplier`, `updateSupplier`, `deleteSupplier` |
| [`SupplierProductService`](src/main/kotlin/ru/itmo/warehousehub/service/SupplierProductService.kt:7) | `getAllSupplierProducts`, `createSupplierProduct`, `updateSupplyPrice`, `deleteSupplierProduct` |
| [`StockItemService`](src/main/kotlin/ru/itmo/warehousehub/service/StockItemService.kt:7) | `getAllStockItems`, `createStockItem`, `updateQuantity`, `deleteStockItem` |
| [`StockMovementService`](src/main/kotlin/ru/itmo/warehousehub/service/StockMovementService.kt:7) | `getAllStockMovements`, `createStockMovement`, `deleteStockMovement` |
| [`OrderItemService`](src/main/kotlin/ru/itmo/warehousehub/service/OrderItemService.kt:7) | `getAllOrderItems`, `createOrderItem`, `updateQuantity`, `deleteOrderItem` |
| [`OrderService`](src/main/kotlin/ru/itmo/warehousehub/service/OrderService.kt:11) | `getAllOrders`, `createOrder` (`@Transactional`) |
| [`ShipmentService`](src/main/kotlin/ru/itmo/warehousehub/service/ShipmentService.kt:8) | `getAllShipments`, `createShipment`, `updateCourrier` (проверка роли `COURIER`), `updateShipmentStatus` |

### Ключевая бизнес-логика: создание заказа

[`OrderService.createOrder()`](src/main/kotlin/ru/itmo/warehousehub/service/OrderService.kt:41) выполняется в транзакции и:

1. Находит клиента по `customerId`.
2. Создаёт `Order` со статусом `CREATED` и нулевой суммой.
3. Для каждой позиции находит товар, проверяет наличие `StockItem` на складах и доступный остаток (`quantity - reserved`).
4. Увеличивает `reserved` у найденного остатка (резервирование).
5. Создаёт `OrderItem` с ценой на момент заказа и накапливает `totalAmount`.
6. Сохраняет позиции, обновляет итоговую сумму заказа и возвращает `OrderResponse`.

## DTO и валидация

DTO разделены на `*Request` (входящие данные, с `jakarta.validation`) и `*Response` (исходящие данные).

| Домен | Request | Response |
|---|---|---|
| Пользователь | [`UserRequest`](src/main/kotlin/ru/itmo/warehousehub/dto/UserRequest.kt:6) | [`UserResponse`](src/main/kotlin/ru/itmo/warehousehub/dto/UserResponse.kt:5) |
| Товар | [`ProductRequest`](src/main/kotlin/ru/itmo/warehousehub/dto/ProductRequest.kt:8) | [`ProductResponse`](src/main/kotlin/ru/itmo/warehousehub/dto/ProductResponse.kt:5) |
| Склад | [`WarehouseRequest`](src/main/kotlin/ru/itmo/warehousehub/dto/WarehouseRequest.kt:5) | [`WarehouseResponse`](src/main/kotlin/ru/itmo/warehousehub/dto/WarehouseResponse.kt:3) |
| Поставщик | [`SupplierRequest`](src/main/kotlin/ru/itmo/warehousehub/dto/SupplierRequest.kt:6) | [`SupplierResponse`](src/main/kotlin/ru/itmo/warehousehub/dto/SupplierResponse.kt:3) |
| Товар поставщика | [`SupplierProductRequest`](src/main/kotlin/ru/itmo/warehousehub/dto/SupplierProductRequest.kt:7) | [`SupplierProductResponse`](src/main/kotlin/ru/itmo/warehousehub/dto/SupplierProductResponse.kt:5) |
| Остаток | [`StockItemRequest`](src/main/kotlin/ru/itmo/warehousehub/dto/StockItemRequest.kt:6) | `StockItemResponse` (файл [`StockItemResponse.kt'`](src/main/kotlin/ru/itmo/warehousehub/dto/StockItemResponse.kt':3) — см. раздел «Известные особенности») |
| Движение товара | [`StockMovementRequest`](src/main/kotlin/ru/itmo/warehousehub/dto/StockMovementRequest.kt:5) | [`StockMovementResponse`](src/main/kotlin/ru/itmo/warehousehub/dto/StockMovementResponse.kt:5) |
| Заказ | [`OrderRequest`](src/main/kotlin/ru/itmo/warehousehub/dto/OrderRequest.kt:6) | [`OrderResponse`](src/main/kotlin/ru/itmo/warehousehub/dto/OrderResponse.kt:7) |
| Позиция заказа | [`OrderItemRequest`](src/main/kotlin/ru/itmo/warehousehub/dto/OrderItemRequest.kt:6) | [`OrderItemResponse`](src/main/kotlin/ru/itmo/warehousehub/dto/OrderItemResponse.kt:5) |
| Отгрузка | [`ShipmentRequest`](src/main/kotlin/ru/itmo/warehousehub/dto/ShipmentRequest.kt:5) | [`ShipmentResponse`](src/main/kotlin/ru/itmo/warehousehub/dto/ShipmentResponse.kt:5) |

## Конфигурация

[`src/main/resources/application.yml`](src/main/resources/application.yml:1):

- Порт приложения: `8081`
- PostgreSQL: `jdbc:postgresql://localhost:5433/warehouse_hub`, пользователь/пароль `postgres/postgres`
- Hibernate: `ddl-auto: validate` (схема управляется только Flyway), `show-sql: true`
- Flyway: включён, миграции из `classpath:db/migration`

[`docker-compose.yml`](docker-compose.yml:1) поднимает контейнер `warehouse-hub-db` (`postgres:16-alpine`) с портом `5433:5432` и томом `pgdata`.

## Запуск

```bash
# 1. Поднять PostgreSQL
docker compose up -d

# 2. Собрать и запустить приложение
./mvnw spring-boot:run

# 3. Запустить тесты
./mvnw test
```

Приложение стартует на `http://localhost:8081`. Flyway автоматически применит миграции `V1` и `V2` при старте.

## Диаграммы

UseCase-диаграмма: исходник — [`UseCase/UseCaseDiagram.puml`](UseCase/UseCaseDiagram.puml:1), изображение — [`UseCase/WarehouseHub_UseCase_Simple_API_DB.png`](UseCase/WarehouseHub_UseCase_Simple_API_DB.png).

ER-диаграмма БД: исходник — [`DB_diagram/diagram_db.pml`](DB_diagram/diagram_db.pml), изображение — [`DB_diagram/WarehouseHub_ER.png`](DB_diagram/WarehouseHub_ER.png).

## Известные особенности текущего состояния

- **Нет REST-слоя**: отсутствуют контроллеры (`@RestController`, `@ControllerAdvice`), поэтому сервисы пока не доступны по HTTP, а API из UseCase-диаграммы не реализованы.
- **Имя файла DTO с опечаткой**: `StockItemResponse` лежит в файле с завершающей одинарной кавычкой — [`src/main/kotlin/ru/itmo/warehousehub/dto/StockItemResponse.kt'`](src/main/kotlin/ru/itmo/warehousehub/dto/StockItemResponse.kt':1). Компилятор Kotlin это допускает, но имя стоит исправить.
- **Репозиторий в файле с опечаткой**: интерфейс `WarehouseRepository` объявлен в файле [`WarehousRepository.kt`](src/main/kotlin/ru/itmo/warehousehub/repository/WarehousRepository.kt:6).
- **Сущность `SupplierProduct` в файле `SupplerProduct.kt`** — аналогичная опечатка в имени файла, на работу не влияет.
- **DTO пока не используются сервисами**: большинство сервисов принимает и возвращает сущности напрямую; DTO задействованы только в [`OrderService`](src/main/kotlin/ru/itmo/warehousehub/service/OrderService.kt:12).
- **Резервирование упрощено**: при создании заказа выбирается первый найденный `StockItem` товара без выбора конкретного склада и без создания записи `StockMovement`.
- **Расхождения JPA-маппинга и DDL**: в сущностях `Product.name` и `Warehouse.name` помечены `unique = true`, а в миграциях уникальность этих полей не задана; `@Column`-ограничения Hibernate при `ddl-auto: validate` проверяет не полностью.
- **Схема и `@OneToMany`**: `Order.items` и `StockItem`-коллекции используют `LAZY`-связи; при сериализации без DTO потребуется учитывать ленивую загрузку.
- **Тесты**: присутствует только `contextLoads()` в [`WarehousehubApplicationTests`](src/test/kotlin/ru/itmo/warehousehub/WarehousehubApplicationTests.kt:7); для его запуска нужна доступная БД PostgreSQL.
