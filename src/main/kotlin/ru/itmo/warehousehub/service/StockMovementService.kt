package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import ru.itmo.warehousehub.dto.StockMovementRequest
import ru.itmo.warehousehub.dto.StockMovementResponse
import ru.itmo.warehousehub.entity.StockMovement
import ru.itmo.warehousehub.exception.BadRequestException
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.StockItemRepository
import ru.itmo.warehousehub.repository.StockMovementRepository

@Service
class StockMovementService(
    private val stockMovementRepository: StockMovementRepository,
    private val stockItemRepository: StockItemRepository
) {
    fun getAllStockMovements(pageable: Pageable): Page<StockMovementResponse> =
        stockMovementRepository.findAll(pageable).map { it.toResponse() }

    fun getStockMovement(id: Long): StockMovementResponse =
        findEntity(id).toResponse()

    fun createStockMovement(request: StockMovementRequest): StockMovementResponse {
        val stockItemId = request.stockItemId
            ?: throw BadRequestException("Не указан остаток (stockItemId)")
        val stockItem = stockItemRepository.findById(stockItemId).orElseThrow {
            NotFoundException("Остаток с ID $stockItemId не найден")
        }
        val movement = StockMovement()
        movement.stockItem = stockItem
        movement.delta = request.delta ?: 0
        movement.reason = request.reason
        return stockMovementRepository.save(movement).toResponse()
    }

    fun deleteStockMovement(id: Long) {
        stockMovementRepository.delete(findEntity(id))
    }

    private fun findEntity(id: Long): StockMovement =
        stockMovementRepository.findById(id).orElseThrow {
            NotFoundException("Движение товара с ID $id не найдено")
        }

    private fun StockMovement.toResponse() = StockMovementResponse(
        id = id,
        stockItemId = stockItem.id,
        delta = delta,
        reason = reason,
        createdAt = createdAt
    )
}
