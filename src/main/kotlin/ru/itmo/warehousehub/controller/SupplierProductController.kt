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
import ru.itmo.warehousehub.dto.SupplierProductRequest
import ru.itmo.warehousehub.dto.SupplierProductResponse
import ru.itmo.warehousehub.service.SupplierProductService
import java.net.URI

@RestController
@RequestMapping("/api/supplier-products")
@Validated
class SupplierProductController(
    private val supplierProductService: SupplierProductService
) {
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<SupplierProductResponse>> {
        val result = supplierProductService.getAllSupplierProducts(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(result.toPageResponse())
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<SupplierProductResponse> =
        ResponseEntity.ok(supplierProductService.getSupplierProduct(id))

    @PostMapping
    fun create(@Valid @RequestBody request: SupplierProductRequest): ResponseEntity<SupplierProductResponse> {
        val created = supplierProductService.createSupplierProduct(request)
        val location = URI.create("/api/supplier-products/${created.id}")
        return ResponseEntity.created(location).body(created)
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: SupplierProductRequest): ResponseEntity<SupplierProductResponse> =
        ResponseEntity.ok(supplierProductService.updateSupplierProduct(id, request))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        supplierProductService.deleteSupplierProduct(id)
        return ResponseEntity.noContent().build()
    }

    @PutMapping("/{id}/supply-price")
    fun updateSupplyPrice(
        @PathVariable id: Long,
        @RequestParam supplyPrice: java.math.BigDecimal
    ): ResponseEntity<SupplierProductResponse> =
        ResponseEntity.ok(supplierProductService.updateSupplyPrice(id, supplyPrice))

}
