package ru.itmo.warehousehub.inventory.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.itmo.warehousehub.inventory.client.ProductCatalogClient
import ru.itmo.warehousehub.inventory.dto.StockItemRequest
import ru.itmo.warehousehub.inventory.dto.StockItemResponse
import ru.itmo.warehousehub.inventory.entity.StockItem
import ru.itmo.warehousehub.inventory.exception.BadRequestException
import ru.itmo.warehousehub.inventory.exception.NotFoundException
import ru.itmo.warehousehub.inventory.repository.StockItemRepository

@Service
class StockItemService(
    private val stockItemRepository: StockItemRepository,
    private val catalogClient: ProductCatalogClient
) {

    fun getAll(pageable: Pageable): Page<StockItemResponse> =
        stockItemRepository.findAll(pageable).map { it.toResponse() }

    fun getById(id: Long): StockItemResponse = findEntity(id).toResponse()

    /** Feign call to product-service validates that product and warehouse exist. */
    fun create(request: StockItemRequest): StockItemResponse {
        val entity = StockItem()
        applyRequest(entity, request)
        return stockItemRepository.save(entity).toResponse()
    }

    fun update(id: Long, request: StockItemRequest): StockItemResponse {
        val entity = findEntity(id)
        applyRequest(entity, request)
        return stockItemRepository.save(entity).toResponse()
    }

    fun updateQuantity(id: Long, quantity: Int): StockItemResponse {
        val entity = findEntity(id)
        entity.quantity = quantity
        return stockItemRepository.save(entity).toResponse()
    }

    fun delete(id: Long) {
        stockItemRepository.delete(findEntity(id))
    }

    private fun applyRequest(entity: StockItem, request: StockItemRequest) {
        val productId = request.productId ?: throw BadRequestException("Не указан товар (productId)")
        val warehouseId = request.warehouseId ?: throw BadRequestException("Не указан склад (warehouseId)")

        // Throws FeignException if the catalog is down, handled as 502/404.
        catalogClient.getProduct(productId)
        catalogClient.getWarehouse(warehouseId)

        entity.productId = productId
        entity.warehouseId = warehouseId
        entity.quantity = request.quantity ?: 0
        entity.reserved = request.reserved ?: 0
    }

    fun findEntity(id: Long): StockItem =
        stockItemRepository.findById(id).orElseThrow {
            NotFoundException("Остаток с ID $id не найден")
        }

    private fun StockItem.toResponse() = StockItemResponse(id, productId, warehouseId, quantity, reserved)
}
