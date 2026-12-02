package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.itmo.warehousehub.dto.SupplierRequest
import ru.itmo.warehousehub.dto.SupplierResponse
import ru.itmo.warehousehub.dto.WarehouseResponse
import ru.itmo.warehousehub.entity.Supplier
import ru.itmo.warehousehub.entity.Warehouse
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.SupplierRepository
import ru.itmo.warehousehub.repository.WarehouseRepository

@Service
class SupplierService(
    private val supplierRepository: SupplierRepository,
    private val warehouseRepository: WarehouseRepository
) {
    fun getAllSuppliers(pageable: Pageable): Page<SupplierResponse> =
        supplierRepository.findAll(pageable).map { it.toResponse() }

    fun getSupplier(id: Long): SupplierResponse =
        findEntity(id).toResponse()

    fun createSupplier(request: SupplierRequest): SupplierResponse {
        val supplier = Supplier()
        supplier.name = request.name
        supplier.contactEmail = request.contactEmail
        return supplierRepository.save(supplier).toResponse()
    }

    fun updateSupplier(id: Long, request: SupplierRequest): SupplierResponse {
        val supplier = findEntity(id)
        request.name?.let { supplier.name = it }
        request.contactEmail?.let { supplier.contactEmail = it }
        return supplierRepository.save(supplier).toResponse()
    }

    fun deleteSupplier(id: Long) {
        supplierRepository.delete(findEntity(id))
    }

    @Transactional(readOnly = true)
    fun getWarehouses(supplierId: Long): List<WarehouseResponse> =
        findEntity(supplierId).warehouses.map { it.toResponse() }

    @Transactional
    fun linkWarehouse(supplierId: Long, warehouseId: Long) {
        val supplier = findEntity(supplierId)
        val warehouse = warehouseRepository.findById(warehouseId)
            .orElseThrow { NotFoundException("Склад с ID $warehouseId не найден") }
        supplier.warehouses.add(warehouse)
    }

    @Transactional
    fun unlinkWarehouse(supplierId: Long, warehouseId: Long) {
        val supplier = findEntity(supplierId)
        supplier.warehouses.removeIf { it.id == warehouseId }
    }

    private fun findEntity(id: Long): Supplier =
        supplierRepository.findById(id).orElseThrow {
            NotFoundException("Поставщик с ID $id не найден")
        }

    private fun Supplier.toResponse() = SupplierResponse(
        id = id,
        name = name,
        contactEmail = contactEmail
    )

    private fun Warehouse.toResponse() = WarehouseResponse(
        id = id,
        name = name,
        address = address
    )
}
