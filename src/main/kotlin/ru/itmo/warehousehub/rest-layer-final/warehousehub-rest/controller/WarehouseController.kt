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
import ru.itmo.warehousehub.dto.WarehouseRequest
import ru.itmo.warehousehub.dto.WarehouseResponse
import ru.itmo.warehousehub.service.WarehouseService
import java.net.URI

@RestController
@RequestMapping("/api/warehouses")
@Validated
class WarehouseController(
    private val warehouseService: WarehouseService
) {
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<WarehouseResponse>> {
        val result = warehouseService.getAllWarehouses(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(result.toPageResponse())
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<WarehouseResponse> =
        ResponseEntity.ok(warehouseService.getWarehouse(id))

    @PostMapping
    fun create(@Valid @RequestBody request: WarehouseRequest): ResponseEntity<WarehouseResponse> {
        val created = warehouseService.createWarehouse(request)
        val location = URI.create("/api/warehouses/${created.id}")
        return ResponseEntity.created(location).body(created)
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: WarehouseRequest): ResponseEntity<WarehouseResponse> =
        ResponseEntity.ok(warehouseService.updateWarehouse(id, request))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        warehouseService.deleteWarehouse(id)
        return ResponseEntity.noContent().build()
    }

}
