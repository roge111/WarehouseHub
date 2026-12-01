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
import ru.itmo.warehousehub.dto.StockItemRequest
import ru.itmo.warehousehub.dto.StockItemResponse
import ru.itmo.warehousehub.service.StockItemService
import java.net.URI

@RestController
@RequestMapping("/api/stock-items")
@Validated
class StockItemController(
    private val stockItemService: StockItemService
) {
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<StockItemResponse>> {
        val result = stockItemService.getAllStockItems(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(result.toPageResponse())
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<StockItemResponse> =
        ResponseEntity.ok(stockItemService.getStockItem(id))

    @PostMapping
    fun create(@Valid @RequestBody request: StockItemRequest): ResponseEntity<StockItemResponse> {
        val created = stockItemService.createStockItem(request)
        val location = URI.create("/api/stock-items/${created.id}")
        return ResponseEntity.created(location).body(created)
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: StockItemRequest): ResponseEntity<StockItemResponse> =
        ResponseEntity.ok(stockItemService.updateStockItem(id, request))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        stockItemService.deleteStockItem(id)
        return ResponseEntity.noContent().build()
    }

    @PutMapping("/{id}/quantity")
    fun updateQuantity(
        @PathVariable id: Long,
        @RequestParam @jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Positive quantity: Int
    ): ResponseEntity<StockItemResponse> =
        ResponseEntity.ok(stockItemService.updateQuantity(id, quantity))

}
