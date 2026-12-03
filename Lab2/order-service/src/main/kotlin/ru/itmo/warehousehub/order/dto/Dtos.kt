package ru.itmo.warehousehub.order.dto

import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import java.math.BigDecimal
import java.time.LocalDateTime

class OrderItemRequest(
    @field:NotNull(message = "ID товара обязателен")
    var productId: Long? = null,

    @field:NotNull(message = "Количество обязательно")
    @field:Positive(message = "Количество должно быть больше нуля")
    var quantity: Int? = null
)

class OrderRequest(
    @field:NotNull(message = "ID клиента не может быть пустым")
    var customerId: Long? = null,

    @field:NotEmpty(message = "Заказ должен содержать хотя бы один товар")
    var items: List<OrderItemRequest> = mutableListOf()
)

class OrderItemResponse(
    var id: Long?,
    var productId: Long?,
    var productName: String?,
    var quantity: Int?,
    var priceAtOrder: BigDecimal?
)

class OrderResponse(
    var id: Long?,
    var customerId: Long?,
    var status: String?,
    var totalAmount: BigDecimal?,
    var createdAt: LocalDateTime?,
    var items: List<OrderItemResponse> = mutableListOf()
)

class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val hasNext: Boolean
)
