package ru.itmo.warehousehub.product.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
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
import reactor.core.publisher.Mono
import ru.itmo.warehousehub.product.dto.PageResponse
import ru.itmo.warehousehub.product.dto.WarehouseRequest
import ru.itmo.warehousehub.product.dto.WarehouseResponse
import ru.itmo.warehousehub.product.service.WarehouseService
import java.net.URI

@RestController
@RequestMapping("/api/warehouses")
@Validated
class WarehouseController(private val warehouseService: WarehouseService) {

    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): Mono<ResponseEntity<PageResponse<WarehouseResponse>>> =
        warehouseService.getAll(page, size).map { result ->
            ResponseEntity.ok()
                .header("X-Total-Count", result.total.toString())
                .body(PageResponse(result.content, result.page, result.size, result.hasNext))
        }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): Mono<ResponseEntity<WarehouseResponse>> =
        warehouseService.getById(id).map { ResponseEntity.ok(it) }

    @PostMapping
    fun create(@Valid @RequestBody request: WarehouseRequest): Mono<ResponseEntity<WarehouseResponse>> =
        warehouseService.create(request).map {
            ResponseEntity.created(URI.create("/api/warehouses/${it.id}")).body(it)
        }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: WarehouseRequest): Mono<ResponseEntity<WarehouseResponse>> =
        warehouseService.update(id, request).map { ResponseEntity.ok(it) }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): Mono<ResponseEntity<Void>> =
        warehouseService.delete(id).thenReturn(ResponseEntity.noContent().build())
}
