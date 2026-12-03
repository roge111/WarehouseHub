package ru.itmo.warehousehub.inventory.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import ru.itmo.warehousehub.inventory.dto.StockMovementRequest
import ru.itmo.warehousehub.inventory.dto.StockMovementResponse
import ru.itmo.warehousehub.inventory.entity.MovementReason
import ru.itmo.warehousehub.inventory.entity.StockMovement
import ru.itmo.warehousehub.inventory.exception.BadRequestException
import ru.itmo.warehousehub.inventory.exception.NotFoundException
import ru.itmo.warehousehub.inventory.repository.StockItemRepository
import ru.itmo.warehousehub.inventory.repository.StockMovementRepository

@Service
class StockMovementService(
    private val stockMovementRepository: StockMovementRepository,
    private val stockItemRepository: StockItemRepository
) {
    fun getAll(pageable: Pageable): Page<StockMovementResponse> =
        stockMovementRepository.findAll(pageable).map { it.toResponse() }

    fun getById(id: Long): StockMovementResponse = findEntity(id).toResponse()

    fun create(request: StockMovementRequest): StockMovementResponse {
        val stockItemId = request.stockItemId ?: throw BadRequestException("Не указан остаток (stockItemId)")
        val stockItem = stockItemRepository.findById(stockItemId).orElseThrow {
            NotFoundException("Остаток с ID $stockItemId не найден")
        }
        val movement = StockMovement()
        movement.stockItem = stockItem
        movement.delta = request.delta ?: 0
        movement.reason = request.reason ?: MovementReason.SUPPLY
        return stockMovementRepository.save(movement).toResponse()
    }

    fun delete(id: Long) {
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
        reason = reason.name,
        createdAt = createdAt
    )
}
