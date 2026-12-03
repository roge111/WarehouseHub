package ru.itmo.warehousehub.inventory.service

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.itmo.warehousehub.inventory.dto.ReleaseRequest
import ru.itmo.warehousehub.inventory.dto.ReserveRequest
import ru.itmo.warehousehub.inventory.dto.ShipRequest
import ru.itmo.warehousehub.inventory.dto.StockOperationResponse
import ru.itmo.warehousehub.inventory.entity.MovementReason
import ru.itmo.warehousehub.inventory.entity.StockItem
import ru.itmo.warehousehub.inventory.entity.StockMovement
import ru.itmo.warehousehub.inventory.exception.BadRequestException
import ru.itmo.warehousehub.inventory.exception.NotFoundException
import ru.itmo.warehousehub.inventory.repository.StockItemRepository
import ru.itmo.warehousehub.inventory.repository.StockMovementRepository

/**
 * Reservation saga participants. Each operation is transactional because it
 * performs a read-modify-write on stock_items and appends an audit row into
 * stock_movements. Both tables must change atomically, otherwise stock and its
 * history diverge.
 */
@Service
class StockReservationService(
    private val stockItemRepository: StockItemRepository,
    private val stockMovementRepository: StockMovementRepository
) {

    @Transactional
    fun reserve(request: ReserveRequest): StockOperationResponse {
        val productId = request.productId ?: throw BadRequestException("Не указан товар (productId)")
        val quantity = request.quantity ?: throw BadRequestException("Не указано количество (quantity)")
        if (quantity <= 0) throw BadRequestException("Количество должно быть больше нуля")

        val stockItems = stockItemRepository.findByProductId(productId)
        if (stockItems.isEmpty()) {
            throw NotFoundException("Товар с ID $productId отсутствует на складах")
        }
        val stockItem = stockItems.firstOrNull { it.available >= quantity }
            ?: throw BadRequestException(
                "Товара с ID $productId недостаточно. Доступно: ${stockItems.maxOf { it.available }}, нужно: $quantity"
            )

        stockItem.reserved += quantity
        stockItemRepository.save(stockItem)
        saveMovement(stockItem, -quantity, MovementReason.ORDER_RESERVE)
        return stockItem.toOperationResponse()
    }

    @Transactional
    fun release(request: ReleaseRequest): StockOperationResponse {
        val stockItemId = request.stockItemId ?: throw BadRequestException("Не указан остаток (stockItemId)")
        val quantity = request.quantity ?: throw BadRequestException("Не указано количество (quantity)")
        val stockItem = stockItemRepository.findById(stockItemId).orElseThrow {
            NotFoundException("Остаток с ID $stockItemId не найден")
        }
        if (stockItem.reserved < quantity) {
            throw BadRequestException("Нельзя освободить $quantity: зарезервировано всего ${stockItem.reserved}")
        }
        stockItem.reserved -= quantity
        stockItemRepository.save(stockItem)
        saveMovement(stockItem, quantity, MovementReason.ORDER_RELEASE)
        return stockItem.toOperationResponse()
    }

    @Transactional
    fun ship(request: ShipRequest): StockOperationResponse {
        val stockItemId = request.stockItemId ?: throw BadRequestException("Не указан остаток (stockItemId)")
        val quantity = request.quantity ?: throw BadRequestException("Не указано количество (quantity)")
        val stockItem = stockItemRepository.findById(stockItemId).orElseThrow {
            NotFoundException("Остаток с ID $stockItemId не найден")
        }
        if (stockItem.reserved < quantity || stockItem.quantity < quantity) {
            throw BadRequestException("Недостаточно остатка для отгрузки $quantity")
        }
        stockItem.quantity -= quantity
        stockItem.reserved -= quantity
        stockItemRepository.save(stockItem)
        saveMovement(stockItem, -quantity, MovementReason.ORDER_SHIP)
        return stockItem.toOperationResponse()
    }

    private fun saveMovement(stockItem: StockItem, delta: Int, reason: MovementReason) {
        val movement = StockMovement()
        movement.stockItem = stockItem
        movement.delta = delta
        movement.reason = reason
        stockMovementRepository.save(movement)
    }

    private fun StockItem.toOperationResponse() =
        StockOperationResponse(id, productId, quantity, reserved)
}
