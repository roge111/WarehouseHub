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
import ru.itmo.warehousehub.dto.StockMovementRequest
import ru.itmo.warehousehub.dto.StockMovementResponse
import ru.itmo.warehousehub.service.StockMovementService
import java.net.URI

@RestController
@RequestMapping("/api/stock-movements")
@Validated
class StockMovementController(
    private val stockMovementService: StockMovementService
) {
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<StockMovementResponse>> {
        val result = stockMovementService.getAllStockMovements(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(result.toPageResponse())
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<StockMovementResponse> =
        ResponseEntity.ok(stockMovementService.getStockMovement(id))

    @PostMapping
    fun create(@Valid @RequestBody request: StockMovementRequest): ResponseEntity<StockMovementResponse> {
        val created = stockMovementService.createStockMovement(request)
        val location = URI.create("/api/stock-movements/${created.id}")
        return ResponseEntity.created(location).body(created)
    }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        stockMovementService.deleteStockMovement(id)
        return ResponseEntity.noContent().build()
    }
}
