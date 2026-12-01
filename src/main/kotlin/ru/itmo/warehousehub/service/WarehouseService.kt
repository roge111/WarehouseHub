package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import ru.itmo.warehousehub.dto.WarehouseRequest
import ru.itmo.warehousehub.dto.WarehouseResponse
import ru.itmo.warehousehub.entity.Warehouse
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.WarehouseRepository

@Service
class WarehouseService(
    private val warehouseRepository: WarehouseRepository
) {
    fun getAllWarehouses(pageable: Pageable): Page<WarehouseResponse> =
        warehouseRepository.findAll(pageable).map { it.toResponse() }

    fun getWarehouse(id: Long): WarehouseResponse =
        findEntity(id).toResponse()

    fun createWarehouse(request: WarehouseRequest): WarehouseResponse {
        val warehouse = Warehouse()
        warehouse.name = request.name
        warehouse.address = request.address
        return warehouseRepository.save(warehouse).toResponse()
    }

    fun updateWarehouse(id: Long, request: WarehouseRequest): WarehouseResponse {
        val warehouse = findEntity(id)
        request.name?.let { warehouse.name = it }
        request.address?.let { warehouse.address = it }
        return warehouseRepository.save(warehouse).toResponse()
    }

    fun deleteWarehouse(id: Long) {
        warehouseRepository.delete(findEntity(id))
    }

    private fun findEntity(id: Long): Warehouse =
        warehouseRepository.findById(id).orElseThrow {
            NotFoundException("Склад с ID $id не найден")
        }

    private fun Warehouse.toResponse() = WarehouseResponse(
        id = id,
        name = name,
        address = address
    )
}
