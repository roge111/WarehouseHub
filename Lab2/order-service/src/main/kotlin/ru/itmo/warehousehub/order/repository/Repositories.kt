package ru.itmo.warehousehub.order.repository

import org.springframework.data.jpa.repository.JpaRepository
import ru.itmo.warehousehub.order.entity.Order
import ru.itmo.warehousehub.order.entity.OrderItem

interface OrderRepository : JpaRepository<Order, Long>

interface OrderItemRepository : JpaRepository<OrderItem, Long> {
    fun findByOrderId(orderId: Long): List<OrderItem>
}
