package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import ru.itmo.warehousehub.dto.OrderItemRequest
import ru.itmo.warehousehub.dto.OrderItemResponse
import ru.itmo.warehousehub.entity.OrderItem
import ru.itmo.warehousehub.exception.BadRequestException
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.OrderItemRepository
import ru.itmo.warehousehub.repository.OrderRepository
import ru.itmo.warehousehub.repository.ProductRepository

@Service
class OrderItemService(
    private val orderItemRepository: OrderItemRepository,
    private val orderRepository: OrderRepository,
    private val productRepository: ProductRepository
) {
    fun getAllOrderItems(pageable: Pageable): Page<OrderItemResponse> =
        orderItemRepository.findAll(pageable).map { it.toResponse() }

    fun getOrderItem(id: Long): OrderItemResponse =
        findEntity(id).toResponse()

    fun createOrderItem(request: OrderItemRequest): OrderItemResponse {
        val orderId = request.orderId
            ?: throw BadRequestException("Не указан заказ (orderId)")
        val order = orderRepository.findById(orderId).orElseThrow {
            NotFoundException("Заказ с ID $orderId не найден")
        }
        val entity = OrderItem()
        entity.order = order
        applyProductAndQuantity(entity, request)
        return orderItemRepository.save(entity).toResponse()
    }

    fun updateOrderItem(id: Long, request: OrderItemRequest): OrderItemResponse {
        val entity = findEntity(id)
        applyProductAndQuantity(entity, request)
        return orderItemRepository.save(entity).toResponse()
    }

    fun updateQuantity(id: Long, quantity: Int): OrderItemResponse {
        val entity = findEntity(id)
        entity.quantity = quantity
        return orderItemRepository.save(entity).toResponse()
    }

    fun deleteOrderItem(id: Long) {
        orderItemRepository.delete(findEntity(id))
    }

    private fun applyProductAndQuantity(entity: OrderItem, request: OrderItemRequest) {
        val productId = request.productId
            ?: throw BadRequestException("Не указан товар (productId)")
        val product = productRepository.findById(productId).orElseThrow {
            NotFoundException("Товар с ID $productId не найден")
        }
        entity.product = product
        entity.quantity = request.quantity ?: 0
        entity.priceAtOrder = product.price
    }

    private fun findEntity(id: Long): OrderItem =
        orderItemRepository.findById(id).orElseThrow {
            NotFoundException("Позиция заказа с ID $id не найдена")
        }

    private fun OrderItem.toResponse() = OrderItemResponse(
        id = id,
        productId = product.id,
        productName = product.name,
        quantity = quantity,
        priceAtOrder = priceAtOrder
    )
}
