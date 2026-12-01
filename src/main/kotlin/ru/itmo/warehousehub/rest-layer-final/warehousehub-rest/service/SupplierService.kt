package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import ru.itmo.warehousehub.dto.SupplierRequest
import ru.itmo.warehousehub.dto.SupplierResponse
import ru.itmo.warehousehub.entity.Supplier
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.SupplierRepository

@Service
class SupplierService(
    private val supplierRepository: SupplierRepository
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

    private fun findEntity(id: Long): Supplier =
        supplierRepository.findById(id).orElseThrow {
            NotFoundException("Поставщик с ID $id не найден")
        }

    private fun Supplier.toResponse() = SupplierResponse(
        id = id,
        name = name,
        contactEmail = contactEmail
    )
}
