package ru.itmo.warehousehub.inventory.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import ru.itmo.warehousehub.inventory.dto.PageResponse
import ru.itmo.warehousehub.inventory.dto.StockItemRequest
import ru.itmo.warehousehub.inventory.dto.StockItemResponse
import ru.itmo.warehousehub.inventory.service.StockItemService
import java.net.URI

@RestController
@RequestMapping("/api/stock-items")
@Validated
class StockItemController(private val stockItemService: StockItemService) {

    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<StockItemResponse>> {
        val result = stockItemService.getAll(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(PageResponse(result.content, result.number, result.size, result.hasNext()))
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<StockItemResponse> =
        ResponseEntity.ok(stockItemService.getById(id))

    @PostMapping
    fun create(@Valid @RequestBody request: StockItemRequest): ResponseEntity<StockItemResponse> {
        val created = stockItemService.create(request)
        return ResponseEntity.created(URI.create("/api/stock-items/${created.id}")).body(created)
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: StockItemRequest): ResponseEntity<StockItemResponse> =
        ResponseEntity.ok(stockItemService.update(id, request))

    @PutMapping("/{id}/quantity")
    fun updateQuantity(
        @PathVariable id: Long,
        @RequestParam @NotNull @Positive quantity: Int
    ): ResponseEntity<StockItemResponse> =
        ResponseEntity.ok(stockItemService.updateQuantity(id, quantity))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        stockItemService.delete(id)
        return ResponseEntity.noContent().build()
    }
}
