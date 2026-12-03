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
import ru.itmo.warehousehub.product.dto.SupplierRequest
import ru.itmo.warehousehub.product.dto.SupplierResponse
import ru.itmo.warehousehub.product.dto.WarehouseResponse
import ru.itmo.warehousehub.product.service.SupplierService
import java.net.URI

@RestController
@RequestMapping("/api/suppliers")
@Validated
class SupplierController(private val supplierService: SupplierService) {

    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): Mono<ResponseEntity<PageResponse<SupplierResponse>>> =
        supplierService.getAll(page, size).map { result ->
            ResponseEntity.ok()
                .header("X-Total-Count", result.total.toString())
                .body(PageResponse(result.content, result.page, result.size, result.hasNext))
        }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): Mono<ResponseEntity<SupplierResponse>> =
        supplierService.getById(id).map { ResponseEntity.ok(it) }

    @PostMapping
    fun create(@Valid @RequestBody request: SupplierRequest): Mono<ResponseEntity<SupplierResponse>> =
        supplierService.create(request).map {
            ResponseEntity.created(URI.create("/api/suppliers/${it.id}")).body(it)
        }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: SupplierRequest): Mono<ResponseEntity<SupplierResponse>> =
        supplierService.update(id, request).map { ResponseEntity.ok(it) }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): Mono<ResponseEntity<Void>> =
        supplierService.delete(id).thenReturn(ResponseEntity.noContent().build())

    @GetMapping("/{id}/warehouses")
    fun warehouses(@PathVariable id: Long): Mono<ResponseEntity<List<WarehouseResponse>>> =
        supplierService.getWarehouses(id).collectList().map { ResponseEntity.ok(it) }

    @PutMapping("/{id}/warehouses/{warehouseId}")
    fun link(@PathVariable id: Long, @PathVariable warehouseId: Long): Mono<ResponseEntity<Void>> =
        supplierService.linkWarehouse(id, warehouseId).thenReturn(ResponseEntity.noContent().build())

    @DeleteMapping("/{id}/warehouses/{warehouseId}")
    fun unlink(@PathVariable id: Long, @PathVariable warehouseId: Long): Mono<ResponseEntity<Void>> =
        supplierService.unlinkWarehouse(id, warehouseId).thenReturn(ResponseEntity.noContent().build())
}
