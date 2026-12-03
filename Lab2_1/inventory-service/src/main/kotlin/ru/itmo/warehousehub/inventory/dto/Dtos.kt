package ru.itmo.warehousehub.inventory.dto

import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.PositiveOrZero
import ru.itmo.warehousehub.inventory.entity.MovementReason
import java.time.LocalDateTime

class StockItemRequest(
    @field:NotNull(message = "ID товара обязателен")
    var productId: Long? = null,

    @field:NotNull(message = "ID склада обязателен")
    var warehouseId: Long? = null,

    @field:NotNull(message = "Количество обязательно")
    @field:PositiveOrZero(message = "Количество не может быть отрицательным")
    var quantity: Int? = null,

    @field:NotNull(message = "Резерв обязателен")
    @field:PositiveOrZero(message = "Резерв не может быть отрицательным")
    var reserved: Int? = null
)

class StockItemResponse(
    var id: Long?,
    var productId: Long?,
    var warehouseId: Long?,
    var quantity: Int?,
    var reserved: Int?
)

class StockMovementRequest(
    @field:NotNull(message = "ID остатка обязателен")
    var stockItemId: Long? = null,

    @field:NotNull(message = "Дельта обязательна")
    var delta: Int? = null,

    @field:NotNull(message = "Причина обязательна")
    var reason: MovementReason? = null
)

class StockMovementResponse(
    var id: Long?,
    var stockItemId: Long?,
    var delta: Int?,
    var reason: String?,
    var createdAt: LocalDateTime?
)

class ReserveRequest(
    @field:NotNull(message = "ID товара обязателен")
    var productId: Long? = null,

    @field:NotNull(message = "Количество обязательно")
    @field:Positive(message = "Количество должно быть больше нуля")
    var quantity: Int? = null
)

class ReleaseRequest(
    @field:NotNull(message = "ID остатка обязателен")
    var stockItemId: Long? = null,

    @field:NotNull(message = "Количество обязательно")
    @field:Positive(message = "Количество должно быть больше нуля")
    var quantity: Int? = null
)

class ShipRequest(
    @field:NotNull(message = "ID остатка обязателен")
    var stockItemId: Long? = null,

    @field:NotNull(message = "Количество обязательно")
    @field:Positive(message = "Количество должно быть больше нуля")
    var quantity: Int? = null
)

class StockOperationResponse(
    var stockItemId: Long?,
    var productId: Long?,
    var quantity: Int?,
    var reserved: Int?
)

class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val hasNext: Boolean
)
