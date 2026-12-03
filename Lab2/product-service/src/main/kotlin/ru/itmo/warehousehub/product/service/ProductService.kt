package ru.itmo.warehousehub.product.service

import org.springframework.stereotype.Service
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import ru.itmo.warehousehub.product.dto.PagedResult
import ru.itmo.warehousehub.product.dto.ProductRequest
import ru.itmo.warehousehub.product.dto.ProductResponse
import ru.itmo.warehousehub.product.entity.Product
import ru.itmo.warehousehub.product.exception.BadRequestException
import ru.itmo.warehousehub.product.exception.NotFoundException
import ru.itmo.warehousehub.product.repository.ProductRepository

@Service
class ProductService(private val productRepository: ProductRepository) {

    fun getAll(page: Int, size: Int): Mono<PagedResult<ProductResponse>> {
        val safeSize = size.coerceIn(1, 50)
        val offset = page * safeSize
        val content = productRepository.findPage(safeSize, offset).map { it.toResponse() }.collectList()
        return Mono.zip(content, productRepository.count()).map { tuple ->
            val items = tuple.t1
            val total = tuple.t2
            PagedResult(items, page, safeSize, offset + items.size < total, total)
        }
    }

    fun getById(id: Long): Mono<ProductResponse> = findEntity(id).map { it.toResponse() }

    fun create(request: ProductRequest): Mono<ProductResponse> {
        val product = Product(
            sku = request.sku,
            name = request.name,
            price = request.price ?: throw BadRequestException("Не указана цена товара")
        )
        return productRepository.save(product).map { it.toResponse() }
    }

    fun update(id: Long, request: ProductRequest): Mono<ProductResponse> =
        findEntity(id)
            .flatMap { product ->
                request.sku?.let { product.sku = it }
                request.name?.let { product.name = it }
                request.price?.let { product.price = it }
                productRepository.save(product)
            }
            .map { it.toResponse() }

    fun delete(id: Long): Mono<Void> =
        findEntity(id).flatMap { productRepository.delete(it) }

    fun scroll(afterId: Long, limit: Int): Flux<ProductResponse> {
        val safeLimit = limit.coerceIn(1, 50)
        val products = if (afterId <= 0) productRepository.findPage(safeLimit, 0)
        else productRepository.findAfter(afterId, safeLimit)
        return products.map { it.toResponse() }
    }

    private fun findEntity(id: Long): Mono<Product> =
        productRepository.findById(id)
            .switchIfEmpty(Mono.error(NotFoundException("Товар с ID $id не найден")))

    private fun Product.toResponse() = ProductResponse(id, sku, name, price, createdAt)
}
