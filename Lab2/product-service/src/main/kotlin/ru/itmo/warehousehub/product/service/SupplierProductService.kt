package ru.itmo.warehousehub.product.service

import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import ru.itmo.warehousehub.product.dto.PagedResult
import ru.itmo.warehousehub.product.dto.SupplierProductRequest
import ru.itmo.warehousehub.product.dto.SupplierProductResponse
import ru.itmo.warehousehub.product.entity.SupplierProduct
import ru.itmo.warehousehub.product.exception.BadRequestException
import ru.itmo.warehousehub.product.exception.NotFoundException
import ru.itmo.warehousehub.product.repository.ProductRepository
import ru.itmo.warehousehub.product.repository.SupplierProductRepository
import ru.itmo.warehousehub.product.repository.SupplierRepository

@Service
class SupplierProductService(
    private val supplierProductRepository: SupplierProductRepository,
    private val supplierRepository: SupplierRepository,
    private val productRepository: ProductRepository
) {

    fun getAll(page: Int, size: Int): Mono<PagedResult<SupplierProductResponse>> {
        val safeSize = size.coerceIn(1, 50)
        val offset = page * safeSize
        val content = supplierProductRepository.findPage(safeSize, offset).map { it.toResponse() }.collectList()
        return Mono.zip(content, supplierProductRepository.count()).map { tuple ->
            val items = tuple.t1
            val total = tuple.t2
            PagedResult(items, page, safeSize, offset + items.size < total, total)
        }
    }

    fun getById(id: Long): Mono<SupplierProductResponse> = findEntity(id).map { it.toResponse() }

    fun create(request: SupplierProductRequest): Mono<SupplierProductResponse> =
        validateReferences(request).flatMap { supplierProduct ->
            supplierProductRepository.save(supplierProduct)
        }.map { it.toResponse() }

    fun update(id: Long, request: SupplierProductRequest): Mono<SupplierProductResponse> =
        findEntity(id)
            .flatMap { existing ->
                validateReferences(request).flatMap { validated ->
                    existing.supplierId = validated.supplierId
                    existing.productId = validated.productId
                    existing.supplyPrice = validated.supplyPrice
                    existing.leadTimeDays = validated.leadTimeDays
                    supplierProductRepository.save(existing)
                }
            }
            .map { it.toResponse() }

    fun delete(id: Long): Mono<Void> =
        findEntity(id).flatMap { supplierProductRepository.delete(it) }

    private fun validateReferences(request: SupplierProductRequest): Mono<SupplierProduct> {
        val supplierId = request.supplierId ?: throw BadRequestException("Не указан поставщик (supplierId)")
        val productId = request.productId ?: throw BadRequestException("Не указан товар (productId)")
        val supplyPrice = request.supplyPrice ?: throw BadRequestException("Не указана цена поставки (supplyPrice)")
        return Mono.zip(
            supplierRepository.findById(supplierId)
                .switchIfEmpty(Mono.error(NotFoundException("Поставщик с ID $supplierId не найден"))),
            productRepository.findById(productId)
                .switchIfEmpty(Mono.error(NotFoundException("Товар с ID $productId не найден")))
        ).map {
            SupplierProduct(
                supplierId = supplierId,
                productId = productId,
                supplyPrice = supplyPrice,
                leadTimeDays = request.leadTimeDays
            )
        }
    }

    private fun findEntity(id: Long): Mono<SupplierProduct> =
        supplierProductRepository.findById(id)
            .switchIfEmpty(Mono.error(NotFoundException("Связь поставщика и товара с ID $id не найдена")))

    private fun SupplierProduct.toResponse() =
        SupplierProductResponse(id, supplierId, productId, supplyPrice, leadTimeDays)
}
