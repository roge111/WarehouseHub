package ru.itmo.warehousehub.product.entity

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Positive
import org.springframework.data.annotation.Id
import org.springframework.data.relational.core.mapping.Column
import org.springframework.data.relational.core.mapping.Table
import java.math.BigDecimal
import java.time.LocalDateTime

@Table("products")
data class Product(
    @Id
    var id: Long? = null,

    @field:NotBlank(message = "SKU обязателен")
    var sku: String? = null,

    @field:NotBlank(message = "Название обязательно")
    var name: String? = null,

    @field:Positive(message = "Цена должна быть положительной")
    var price: BigDecimal = BigDecimal.ZERO,

    @Column("created_at")
    var createdAt: LocalDateTime = LocalDateTime.now()
)

@Table("suppliers")
data class Supplier(
    @Id
    var id: Long? = null,

    @field:NotBlank(message = "Название поставщика обязательно")
    var name: String? = null,

    @Column("contact_email")
    var contactEmail: String? = null
)

@Table("warehouses")
data class Warehouse(
    @Id
    var id: Long? = null,

    @field:NotBlank(message = "Название склада обязательно")
    var name: String? = null,

    @field:NotBlank(message = "Адрес склада обязателен")
    var address: String? = null
)

/**
 * Many-to-Many between Supplier and Product with extra columns
 * (supply_price, lead_time_days).
 */
@Table("supplier_products")
data class SupplierProduct(
    @Id
    var id: Long? = null,

    @Column("supplier_id")
    var supplierId: Long = 0,

    @Column("product_id")
    var productId: Long = 0,

    @Column("supply_price")
    var supplyPrice: BigDecimal = BigDecimal.ZERO,

    @Column("lead_time_days")
    var leadTimeDays: Int? = null
)

/**
 * Plain Many-to-Many between Supplier and Warehouse.
 */
@Table("supplier_warehouses")
data class SupplierWarehouse(
    @Id
    var id: Long? = null,

    @Column("supplier_id")
    var supplierId: Long = 0,

    @Column("warehouse_id")
    var warehouseId: Long = 0
)
