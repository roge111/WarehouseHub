package ru.itmo.warehousehub.inventory.repository

import org.springframework.data.jpa.repository.JpaRepository
import ru.itmo.warehousehub.inventory.entity.StockItem
import ru.itmo.warehousehub.inventory.entity.StockMovement

interface StockItemRepository : JpaRepository<StockItem, Long> {
    fun findByProductId(productId: Long): List<StockItem>
    fun findByProductIdAndWarehouseId(productId: Long, warehouseId: Long): StockItem?
}

interface StockMovementRepository : JpaRepository<StockMovement, Long> {
    fun findByStockItemId(stockItemId: Long): List<StockMovement>
}
