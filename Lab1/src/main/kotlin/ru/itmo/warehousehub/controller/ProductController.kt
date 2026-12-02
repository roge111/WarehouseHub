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
import ru.itmo.warehousehub.dto.ProductRequest
import ru.itmo.warehousehub.dto.ProductResponse
import ru.itmo.warehousehub.service.ProductService
import java.net.URI
import org.springframework.http.HttpHeaders




@RestController
@RequestMapping("/api/products")
@Validated
class ProductController(
    private val productService: ProductService
) {
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<ProductResponse>> {
        val result = productService.getAllProducts(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(result.toPageResponse())
    }
    @GetMapping("/scroll")
    fun scroll(
        @RequestParam(defaultValue = "0") after: Long,
        @RequestParam(defaultValue = "20") limit: Int,
    ): ResponseEntity<List<ProductResponse>> {
        val items = productService.findScroll(after, limit)
        val headers = HttpHeaders().apply {
            items.lastOrNull()?.id?.let { add("X-Next-After", it.toString()) }
        }
        return ResponseEntity.ok().headers(headers).body(items)
    }


    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<ProductResponse> =
        ResponseEntity.ok(productService.getProduct(id))

    @PostMapping
    fun create(@Valid @RequestBody request: ProductRequest): ResponseEntity<ProductResponse> {
        val created = productService.createProduct(request)
        val location = URI.create("/api/products/${created.id}")
        return ResponseEntity.created(location).body(created)
    }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: ProductRequest): ResponseEntity<ProductResponse> =
        ResponseEntity.ok(productService.updateProduct(id, request))

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        productService.deleteProduct(id)
        return ResponseEntity.noContent().build()
    }

}
