package ru.itmo.warehousehub.product.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.HttpHeaders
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
import ru.itmo.warehousehub.product.dto.ProductRequest
import ru.itmo.warehousehub.product.dto.ProductResponse
import ru.itmo.warehousehub.product.service.ProductService
import java.net.URI

@RestController
@RequestMapping("/api/products")
@Validated
class ProductController(private val productService: ProductService) {

    /** Paginated list, total count is exposed through the X-Total-Count header. */
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): Mono<ResponseEntity<PageResponse<ProductResponse>>> =
        productService.getAll(page, size).map { result ->
            ResponseEntity.ok()
                .header("X-Total-Count", result.total.toString())
                .body(PageResponse(result.content, result.page, result.size, result.hasNext))
        }

    /** Infinite scroll: only a slice and the next cursor, no total count. */
    @GetMapping("/scroll")
    fun scroll(
        @RequestParam(defaultValue = "0") after: Long,
        @RequestParam(defaultValue = "20") limit: Int
    ): Mono<ResponseEntity<List<ProductResponse>>> =
        productService.scroll(after, limit).collectList().map { items ->
            val headers = HttpHeaders()
            items.lastOrNull()?.id?.let { headers.add("X-Next-After", it.toString()) }
            ResponseEntity.ok().headers(headers).body(items)
        }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): Mono<ResponseEntity<ProductResponse>> =
        productService.getById(id).map { ResponseEntity.ok(it) }

    @PostMapping
    fun create(@Valid @RequestBody request: ProductRequest): Mono<ResponseEntity<ProductResponse>> =
        productService.create(request).map {
            ResponseEntity.created(URI.create("/api/products/${it.id}")).body(it)
        }

    @PutMapping("/{id}")
    fun update(@PathVariable id: Long, @Valid @RequestBody request: ProductRequest): Mono<ResponseEntity<ProductResponse>> =
        productService.update(id, request).map { ResponseEntity.ok(it) }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): Mono<ResponseEntity<Void>> =
        productService.delete(id).thenReturn(ResponseEntity.noContent().build())
}
