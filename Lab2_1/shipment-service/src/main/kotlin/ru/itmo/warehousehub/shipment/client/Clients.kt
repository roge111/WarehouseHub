package ru.itmo.warehousehub.shipment.client

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import java.math.BigDecimal
import java.time.LocalDateTime

@FeignClient(name = "order-service", primary = false)
interface OrderClient {
    @GetMapping("/api/orders/{id}")
    fun getOrder(@PathVariable("id") id: Long): OrderDto
}

@FeignClient(name = "user-service", primary = false)
interface UserClient {
    @GetMapping("/api/users/{id}")
    fun getUser(@PathVariable("id") id: Long): UserDto
}

data class OrderDto(
    val id: Long?,
    val customerId: Long?,
    val status: String?,
    val totalAmount: BigDecimal?,
    val createdAt: LocalDateTime?
)

data class UserDto(
    val id: Long?,
    val email: String?,
    val fullName: String?,
    val role: String?,
    val createdAt: LocalDateTime?
)
