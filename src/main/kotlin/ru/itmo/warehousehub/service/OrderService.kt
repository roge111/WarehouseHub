package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.itmo.warehousehub.dto.OrderItemResponse
import ru.itmo.warehousehub.dto.OrderRequest
import ru.itmo.warehousehub.dto.OrderResponse
import ru.itmo.warehousehub.entity.Order
import ru.itmo.warehousehub.entity.OrderItem
import ru.itmo.warehousehub.entity.OrderStatus
import ru.itmo.warehousehub.exception.BadRequestException
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.OrderItemRepository
import ru.itmo.warehousehub.repository.OrderRepository
import ru.itmo.warehousehub.repository.ProductRepository
import ru.itmo.warehousehub.repository.StockItemRepository
import ru.itmo.warehousehub.repository.UserRepository
import java.math.BigDecimal

@Service
class OrderService(
    private val orderRepository: OrderRepository,
    private val orderItemRepository: OrderItemRepository,
    private val userRepository: UserRepository,
    private val productRepository: ProductRepository,
    private val stockItemRepository: StockItemRepository
) {
    // Пагинация обязательна по заданию: findAll без Pageable использовать нельзя
    fun getAllOrders(pageable: Pageable): Page<OrderResponse> =
        orderRepository.findAll(pageable).map { order ->
            OrderResponse(
                id = order.id,
                customerId = order.customer.id,
                status = order.status.name,
                totalAmount = order.totalAmount,
                createdAt = order.createdAt,
                items = order.items.map { it.toResponse() }
            )
        }

    @Transactional
    fun createOrder(request: OrderRequest): OrderResponse {
        // 1. Ищем клиента
        val customerId = request.customerId
            ?: throw BadRequestException("Не указан клиент (customerId)")
        val customer = userRepository.findById(customerId).orElseThrow {
            NotFoundException("Клиент с ID $customerId не найден")
        }

        // 2. Создаём заказ: сущность без аргументов конструктора, поля заполняем присваиванием
        val order = Order()
        order.customer = customer
        order.status = OrderStatus.CREATED
        order.totalAmount = BigDecimal.ZERO
        val savedOrder = orderRepository.save(order)
        var totalAmount = BigDecimal.ZERO

        // 3. Обрабатываем каждую позицию
        val orderItems = request.items.map { itemReq ->
            val productId = itemReq.productId
                ?: throw BadRequestException("Не указан товар (productId) в позиции заказа")
            val quantity = itemReq.quantity
                ?: throw BadRequestException("Не указано количество (quantity) в позиции заказа")
            if (quantity <= 0) {
                throw BadRequestException("Количество товара должно быть больше нуля")
            }

            val product = productRepository.findById(productId).orElseThrow {
                NotFoundException("Товар с ID $productId не найден")
            }

            val stockItems = stockItemRepository.findByProductId(productId)
            if (stockItems.isEmpty()) {
                throw NotFoundException("Товар ${product.name} отсутствует на складах")
            }

            // Берём первый склад с остатками (для простоты)
            val stockItem = stockItems.first()
            val available = stockItem.quantity - stockItem.reserved
            if (available < quantity) {
                throw BadRequestException(
                    "Товара ${product.name} недостаточно. Доступно: $available, нужно: $quantity"
                )
            }

            // Резервируем товар
            stockItem.reserved += quantity
            stockItemRepository.save(stockItem)

            val price = product.price
            totalAmount = totalAmount.add(price.multiply(BigDecimal(quantity)))

            val item = OrderItem()
            item.order = savedOrder
            item.product = product
            item.quantity = quantity
            item.priceAtOrder = price
            item
        }

        // 4. Сохраняем позиции
        val savedItems = orderItemRepository.saveAll(orderItems)

        // 5. Обновляем общую сумму заказа
        savedOrder.totalAmount = totalAmount
        savedOrder.items = savedItems.toMutableList()
        orderRepository.save(savedOrder)

        // 6. Формируем ответ
        return OrderResponse(
            id = savedOrder.id,
            customerId = customer.id,
            status = savedOrder.status.name,
            totalAmount = savedOrder.totalAmount,
            createdAt = savedOrder.createdAt,
            items = savedItems.map { it.toResponse() }
        )
    }

    private fun OrderItem.toResponse() = OrderItemResponse(
        id = id,
        productId = product.id,
        productName = product.name,
        quantity = quantity,
        priceAtOrder = priceAtOrder
    )
}
