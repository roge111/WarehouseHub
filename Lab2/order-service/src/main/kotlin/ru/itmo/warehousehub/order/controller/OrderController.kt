package ru.itmo.warehousehub.order.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import ru.itmo.warehousehub.order.dto.OrderRequest
import ru.itmo.warehousehub.order.dto.OrderResponse
import ru.itmo.warehousehub.order.dto.PageResponse
import ru.itmo.warehousehub.order.service.OrderService
import java.net.URI

@RestController
@RequestMapping("/api/orders")
@Validated
class OrderController(private val orderService: OrderService) {

    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<OrderResponse>> {
        val result = orderService.getAll(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(PageResponse(result.content, result.number, result.size, result.hasNext()))
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<OrderResponse> =
        ResponseEntity.ok(orderService.getById(id))

    @PostMapping
    fun create(@Valid @RequestBody request: OrderRequest): ResponseEntity<OrderResponse> {
        val created = orderService.createOrder(request)
        return ResponseEntity.created(URI.create("/api/orders/${created.id}")).body(created)
    }

    @PostMapping("/{id}/cancel")
    fun cancel(@PathVariable id: Long): ResponseEntity<OrderResponse> =
        ResponseEntity.ok(orderService.cancelOrder(id))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        orderService.deleteOrder(id)
        return ResponseEntity.noContent().build()
    }
}
