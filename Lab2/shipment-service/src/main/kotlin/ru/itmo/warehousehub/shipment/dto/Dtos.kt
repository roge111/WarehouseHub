package ru.itmo.warehousehub.shipment.dto

import jakarta.validation.constraints.NotNull
import ru.itmo.warehousehub.shipment.entity.ShipmentStatus
import java.time.LocalDateTime

class ShipmentRequest(
    @field:NotNull(message = "ID заказа обязателен")
    var orderId: Long? = null,

    var courierId: Long? = null,

    var status: ShipmentStatus? = null
)

class ShipmentResponse(
    var id: Long?,
    var orderId: Long?,
    var courierId: Long?,
    var status: String?,
    var dispatchedAt: LocalDateTime?,
    var deliveredAt: LocalDateTime?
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
