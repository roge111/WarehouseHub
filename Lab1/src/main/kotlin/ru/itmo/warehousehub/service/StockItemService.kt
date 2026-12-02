package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import ru.itmo.warehousehub.dto.StockItemRequest
import ru.itmo.warehousehub.dto.StockItemResponse
import ru.itmo.warehousehub.entity.StockItem
import ru.itmo.warehousehub.exception.BadRequestException
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.ProductRepository
import ru.itmo.warehousehub.repository.StockItemRepository
import ru.itmo.warehousehub.repository.WarehouseRepository

@Service
class StockItemService(
    private val stockItemRepository: StockItemRepository,
    private val productRepository: ProductRepository,
    private val warehouseRepository: WarehouseRepository
) {
    fun getAllStockItems(pageable: Pageable): Page<StockItemResponse> =
        stockItemRepository.findAll(pageable).map { it.toResponse() }

    fun getStockItem(id: Long): StockItemResponse =
        findEntity(id).toResponse()

    fun createStockItem(request: StockItemRequest): StockItemResponse {
        val entity = StockItem()
        applyRequest(entity, request)
        return stockItemRepository.save(entity).toResponse()
    }

    fun updateStockItem(id: Long, request: StockItemRequest): StockItemResponse {
        val entity = findEntity(id)
        applyRequest(entity, request)
        return stockItemRepository.save(entity).toResponse()
    }

    fun updateQuantity(id: Long, quantity: Int): StockItemResponse {
        val entity = findEntity(id)
        entity.quantity = quantity
        return stockItemRepository.save(entity).toResponse()
    }

    fun deleteStockItem(id: Long) {
        stockItemRepository.delete(findEntity(id))
    }

    private fun applyRequest(entity: StockItem, request: StockItemRequest) {
        val productId = request.productId
            ?: throw BadRequestException("Не указан товар (productId)")
        val warehouseId = request.warehouseId
            ?: throw BadRequestException("Не указан склад (warehouseId)")
        entity.product = productRepository.findById(productId).orElseThrow {
            NotFoundException("Товар с ID $productId не найден")
        }
        entity.warehouse = warehouseRepository.findById(warehouseId).orElseThrow {
            NotFoundException("Склад с ID $warehouseId не найден")
        }
        entity.quantity = request.quantity ?: 0
        entity.reserved = request.reserved ?: 0
    }

    private fun findEntity(id: Long): StockItem =
        stockItemRepository.findById(id).orElseThrow {
            NotFoundException("Остаток с ID $id не найден")
        }

    private fun StockItem.toResponse() = StockItemResponse(
        id = id,
        productId = product.id,
        warehouseId = warehouse.id,
        quantity = quantity,
        reserved = reserved
    )
}
