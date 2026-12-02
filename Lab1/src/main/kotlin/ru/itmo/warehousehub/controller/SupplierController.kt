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
import ru.itmo.warehousehub.dto.SupplierRequest
import ru.itmo.warehousehub.dto.SupplierResponse
import ru.itmo.warehousehub.service.SupplierService
import java.net.URI
import ru.itmo.warehousehub.dto.WarehouseResponse


@RestController
@RequestMapping("/api/suppliers")
@Validated
class SupplierController(
    private val supplierService: SupplierService
) {
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<SupplierResponse>> {
        val result = supplierService.getAllSuppliers(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(result.toPageResponse())
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<SupplierResponse> =
        ResponseEntity.ok(supplierService.getSupplier(id))

    @PostMapping
    fun create(@Valid @RequestBody request: SupplierRequest): ResponseEntity<SupplierResponse> {
        val created = supplierService.createSupplier(request)
        val location = URI.create("/api/suppliers/${created.id}")
        return ResponseEntity.created(location).body(created)
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: SupplierRequest): ResponseEntity<SupplierResponse> =
        ResponseEntity.ok(supplierService.updateSupplier(id, request))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        supplierService.deleteSupplier(id)
        return ResponseEntity.noContent().build()
    }




    @GetMapping("/{id}/warehouses")
    fun warehouses(@PathVariable id: Long): List<WarehouseResponse> =
        supplierService.getWarehouses(id)

    @PutMapping("/{id}/warehouses/{warehouseId}")
    fun link(@PathVariable id: Long, @PathVariable warehouseId: Long): ResponseEntity<Void> {
        supplierService.linkWarehouse(id, warehouseId)
        return ResponseEntity.noContent().build()
    }

    @DeleteMapping("/{id}/warehouses/{warehouseId}")
    fun unlink(@PathVariable id: Long, @PathVariable warehouseId: Long): ResponseEntity<Void> {
        supplierService.unlinkWarehouse(id, warehouseId)
        return ResponseEntity.noContent().build()
    }


}
