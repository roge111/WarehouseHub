package ru.itmo.warehousehub.dto

import jakarta.validation.constraints.NotNull
import ru.itmo.warehousehub.entity.ShipmentStatus

class ShipmentRequest(
    @field:NotNull(message = "ID заказа обязателен")
    var orderId: Long? = null,

    var courierId: Long? = null, // Может быть null, если курьер еще не назначен

    var status: ShipmentStatus? = null
)
