package ru.itmo.warehousehub.inventory.controller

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
import ru.itmo.warehousehub.inventory.dto.PageResponse
import ru.itmo.warehousehub.inventory.dto.StockMovementRequest
import ru.itmo.warehousehub.inventory.dto.StockMovementResponse
import ru.itmo.warehousehub.inventory.service.StockMovementService
import java.net.URI

@RestController
@RequestMapping("/api/stock-movements")
@Validated
class StockMovementController(private val stockMovementService: StockMovementService) {

    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<StockMovementResponse>> {
        val result = stockMovementService.getAll(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(PageResponse(result.content, result.number, result.size, result.hasNext()))
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<StockMovementResponse> =
        ResponseEntity.ok(stockMovementService.getById(id))

    @PostMapping
    fun create(@Valid @RequestBody request: StockMovementRequest): ResponseEntity<StockMovementResponse> {
        val created = stockMovementService.create(request)
        return ResponseEntity.created(URI.create("/api/stock-movements/${created.id}")).body(created)
    }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        stockMovementService.delete(id)
        return ResponseEntity.noContent().build()
    }
}
