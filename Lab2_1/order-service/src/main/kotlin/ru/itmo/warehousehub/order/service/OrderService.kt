package ru.itmo.warehousehub.order.service

import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.itmo.warehousehub.order.client.InventoryClient
import ru.itmo.warehousehub.order.client.ProductClient
import ru.itmo.warehousehub.order.client.ReleaseRequest
import ru.itmo.warehousehub.order.client.ReserveRequest
import ru.itmo.warehousehub.order.dto.OrderItemResponse
import ru.itmo.warehousehub.order.dto.OrderRequest
import ru.itmo.warehousehub.order.dto.OrderResponse
import ru.itmo.warehousehub.order.entity.Order
import ru.itmo.warehousehub.order.entity.OrderItem
import ru.itmo.warehousehub.order.entity.OrderStatus
import ru.itmo.warehousehub.order.exception.BadRequestException
import ru.itmo.warehousehub.order.exception.NotFoundException
import ru.itmo.warehousehub.order.repository.OrderRepository
import java.math.BigDecimal

@Service
class OrderService(
    private val orderRepository: OrderRepository,
    private val productClient: ProductClient,
    private val inventoryClient: InventoryClient
) {
    private val log = LoggerFactory.getLogger(OrderService::class.java)

    @Transactional(readOnly = true)
    fun getAll(pageable: Pageable): Page<OrderResponse> =
        orderRepository.findAll(pageable).map { it.toResponse() }

    @Transactional(readOnly = true)
    fun getById(id: Long): OrderResponse = findEntity(id).toResponse()

    /**
     * Saga-style order creation.
     *
     * There is no distributed transaction across product/inventory/order databases.
     * Each reservation is a local transaction in inventory-service; if a later step
     * fails we compensate the already reserved items (release) and let the local
     * order transaction roll back.
     */
    @Transactional
    fun createOrder(request: OrderRequest): OrderResponse {
        val customerId = request.customerId ?: throw BadRequestException("Не указан клиент (customerId)")
        if (request.items.isEmpty()) throw BadRequestException("Заказ должен содержать хотя бы один товар")

        val reserved = mutableListOf<ReleaseRequest>()
        val items = mutableListOf<OrderItem>()
        var totalAmount = BigDecimal.ZERO

        try {
            for (itemRequest in request.items) {
                val productId = itemRequest.productId
                    ?: throw BadRequestException("Не указан товар (productId) в позиции заказа")
                val quantity = itemRequest.quantity
                    ?: throw BadRequestException("Не указано количество (quantity) в позиции заказа")
                if (quantity <= 0) throw BadRequestException("Количество товара должно быть больше нуля")

                // Feign + Circuit Breaker: product price/name from product-service.
                val product = productClient.getProduct(productId)
                val price = product.price
                    ?: throw BadRequestException("У товара $productId не задана цена")

                // Feign + Circuit Breaker: reserve stock in inventory-service.
                val reservation = inventoryClient.reserve(ReserveRequest(productId, quantity))
                val stockItemId = reservation.stockItemId
                    ?: throw BadRequestException("Сервис остатков не вернул stockItemId")
                reserved.add(ReleaseRequest(stockItemId, quantity))

                val item = OrderItem()
                item.productId = productId
                item.productName = product.name
                item.stockItemId = stockItemId
                item.quantity = quantity
                item.priceAtOrder = price
                items.add(item)
                totalAmount = totalAmount.add(price.multiply(BigDecimal(quantity)))
            }
        } catch (ex: Exception) {
            compensate(reserved)
            throw ex
        }

        val order = Order()
        order.customerId = customerId
        order.status = OrderStatus.CREATED
        order.totalAmount = totalAmount
        items.forEach { it.order = order }
        order.items = items

        return orderRepository.save(order).toResponse()
    }

    /**
     * Cancellation is the second transactional business operation: it updates the
     * order row and releases every reservation. If a release fails the order is
     * still cancelled locally, but the failure is logged for a retry job.
     */
    @Transactional
    fun cancelOrder(id: Long): OrderResponse {
        val order = findEntity(id)
        if (order.status == OrderStatus.CANCELLED) return order.toResponse()

        order.items.forEach { item ->
            val stockItemId = item.stockItemId
            if (stockItemId != null) {
                runCatching { inventoryClient.release(ReleaseRequest(stockItemId, item.quantity)) }
                    .onFailure { log.warn("Не удалось освободить резерв stockItemId={} для заказа {}", stockItemId, id, it) }
            }
        }
        order.status = OrderStatus.CANCELLED
        return orderRepository.save(order).toResponse()
    }

    @Transactional
    fun deleteOrder(id: Long) {
        orderRepository.delete(findEntity(id))
    }

    private fun compensate(reserved: List<ReleaseRequest>) {
        reserved.forEach { reservation ->
            runCatching { inventoryClient.release(reservation) }
                .onFailure { log.warn("Компенсация не удалась для stockItemId={}", reservation.stockItemId, it) }
        }
    }

    private fun findEntity(id: Long): Order =
        orderRepository.findById(id).orElseThrow { NotFoundException("Заказ с ID $id не найден") }

    private fun Order.toResponse() = OrderResponse(
        id = id,
        customerId = customerId,
        status = status.name,
        totalAmount = totalAmount,
        createdAt = createdAt,
        items = items.map { it.toResponse() }
    )

    private fun OrderItem.toResponse() = OrderItemResponse(
        id = id,
        productId = productId,
        productName = productName,
        quantity = quantity,
        priceAtOrder = priceAtOrder
    )
}
