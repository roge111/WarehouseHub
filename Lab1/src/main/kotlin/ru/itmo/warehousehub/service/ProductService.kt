package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import ru.itmo.warehousehub.dto.ProductRequest
import ru.itmo.warehousehub.dto.ProductResponse
import ru.itmo.warehousehub.entity.Product
import ru.itmo.warehousehub.exception.BadRequestException
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.ProductRepository
import org.springframework.data.domain.PageRequest
import org.springframework.transaction.annotation.Transactional


@Service
class ProductService(
    private val productRepository: ProductRepository
) {
    fun getAllProducts(pageable: Pageable): Page<ProductResponse> =
        productRepository.findAll(pageable).map { it.toResponse() }

    fun getProduct(id: Long): ProductResponse =
        findEntity(id).toResponse()

    fun createProduct(request: ProductRequest): ProductResponse {
        val price = request.price
            ?: throw BadRequestException("Не указана цена товара")
        val product = Product()
        product.sku = request.sku
        product.name = request.name
        product.price = price
        return productRepository.save(product).toResponse()
    }

    fun updateProduct(id: Long, request: ProductRequest): ProductResponse {
        val product = findEntity(id)
        request.sku?.let { product.sku = it }
        request.name?.let { product.name = it }
        request.price?.let { product.price = it }
        return productRepository.save(product).toResponse()
    }

    fun deleteProduct(id: Long) {
        productRepository.delete(findEntity(id))
    }

    private fun findEntity(id: Long): Product =
        productRepository.findById(id).orElseThrow {
            NotFoundException("Товар с ID $id не найден")
        }

    private fun Product.toResponse() = ProductResponse(
        id = id,
        sku = sku,
        name = name,
        price = price
    )

    @Transactional(readOnly = true)
    fun findScroll(afterId: Long, limit: Int): List<ProductResponse> {
        val safeLimit = minOf(limit, 50)                       
        val page = PageRequest.of(0, safeLimit)
        val products = if (afterId <= 0)
            productRepository.findAllByOrderByIdAsc(page)
        else
            productRepository.findByIdGreaterThanOrderByIdAsc(afterId, page)
        return products.map { it.toResponse() }
    }
}
