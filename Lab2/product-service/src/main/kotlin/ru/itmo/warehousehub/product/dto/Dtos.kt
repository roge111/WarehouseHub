package ru.itmo.warehousehub.product.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import java.math.BigDecimal
import java.time.LocalDateTime

class ProductRequest(
    @field:NotBlank(message = "SKU не может быть пустым")
    var sku: String? = null,

    @field:NotBlank(message = "Название не может быть пустым")
    var name: String? = null,

    @field:NotNull(message = "Цена обязательна")
    @field:Positive(message = "Цена должна быть больше нуля")
    var price: BigDecimal? = null
)

class ProductResponse(
    var id: Long?,
    var sku: String?,
    var name: String?,
    var price: BigDecimal?,
    var createdAt: LocalDateTime?
)

class SupplierRequest(
    @field:NotBlank(message = "Название поставщика не может быть пустым")
    var name: String? = null,

    @field:Email(message = "Некорректный формат email")
    var contactEmail: String? = null
)

class SupplierResponse(
    var id: Long?,
    var name: String?,
    var contactEmail: String?
)

class WarehouseRequest(
    @field:NotBlank(message = "Название склада не может быть пустым")
    var name: String? = null,

    @field:NotBlank(message = "Адрес не может быть пустым")
    var address: String? = null
)

class WarehouseResponse(
    var id: Long?,
    var name: String?,
    var address: String?
)

class SupplierProductRequest(
    @field:NotNull(message = "ID поставщика обязателен")
    var supplierId: Long? = null,

    @field:NotNull(message = "ID товара обязателен")
    var productId: Long? = null,

    @field:NotNull(message = "Цена поставки обязательна")
    @field:Positive(message = "Цена должна быть больше нуля")
    var supplyPrice: BigDecimal? = null,

    var leadTimeDays: Int? = null
)

class SupplierProductResponse(
    var id: Long?,
    var supplierId: Long?,
    var productId: Long?,
    var supplyPrice: BigDecimal?,
    var leadTimeDays: Int?
)

class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val hasNext: Boolean
)

class PagedResult<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val hasNext: Boolean,
    val total: Long
)
