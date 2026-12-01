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
import ru.itmo.warehousehub.dto.OrderRequest
import ru.itmo.warehousehub.dto.OrderResponse
import ru.itmo.warehousehub.service.OrderService
import java.net.URI

@RestController
@RequestMapping("/api/orders")
@Validated
class OrderController(
    private val orderService: OrderService
) {
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<OrderResponse>> {
        val result = orderService.getAllOrders(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(result.toPageResponse())
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<OrderResponse> =
        ResponseEntity.ok(orderService.getOrder(id))

    @PostMapping
    fun create(@Valid @RequestBody request: OrderRequest): ResponseEntity<OrderResponse> {
        val created = orderService.createOrder(request)
        val location = URI.create("/api/orders/${created.id}")
        return ResponseEntity.created(location).body(created)
    }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        orderService.deleteOrder(id)
        return ResponseEntity.noContent().build()
    }
}
