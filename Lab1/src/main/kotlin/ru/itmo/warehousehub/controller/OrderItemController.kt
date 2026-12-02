package ru.itmo.warehousehub.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import ru.itmo.warehousehub.api.PageResponse
import ru.itmo.warehousehub.api.toPageResponse
import ru.itmo.warehousehub.dto.OrderItemRequest
import ru.itmo.warehousehub.dto.OrderItemResponse
import ru.itmo.warehousehub.service.OrderItemService
import java.net.URI

@RestController
@RequestMapping("/api/order-items")
@Validated
class OrderItemController(
    private val orderItemService: OrderItemService
) {
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<OrderItemResponse>> {
        val result = orderItemService.getAllOrderItems(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(result.toPageResponse())
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<OrderItemResponse> =
        ResponseEntity.ok(orderItemService.getOrderItem(id))

    @PostMapping
    fun create(@Valid @RequestBody request: OrderItemRequest): ResponseEntity<OrderItemResponse> {
        val created = orderItemService.createOrderItem(request)
        val location = URI.create("/api/order-items/${created.id}")
        return ResponseEntity.created(location).body(created)
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: OrderItemRequest): ResponseEntity<OrderItemResponse> =
        ResponseEntity.ok(orderItemService.updateOrderItem(id, request))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        orderItemService.deleteOrderItem(id)
        return ResponseEntity.noContent().build()
    }

    @PutMapping("/{id}/quantity")
    fun updateQuantity(
        @PathVariable id: Long,
        @RequestParam @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Positive quantity: Int
    ): ResponseEntity<OrderItemResponse> =
        ResponseEntity.ok(orderItemService.updateQuantity(id, quantity))

}
