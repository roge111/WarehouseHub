package ru.itmo.warehousehub.product.service

import org.springframework.stereotype.Service
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import ru.itmo.warehousehub.product.dto.PagedResult
import ru.itmo.warehousehub.product.dto.SupplierRequest
import ru.itmo.warehousehub.product.dto.SupplierResponse
import ru.itmo.warehousehub.product.dto.WarehouseResponse
import ru.itmo.warehousehub.product.entity.Supplier
import ru.itmo.warehousehub.product.entity.SupplierWarehouse
import ru.itmo.warehousehub.product.exception.NotFoundException
import ru.itmo.warehousehub.product.repository.SupplierRepository
import ru.itmo.warehousehub.product.repository.SupplierWarehouseRepository
import ru.itmo.warehousehub.product.repository.WarehouseRepository

@Service
class SupplierService(
    private val supplierRepository: SupplierRepository,
    private val warehouseRepository: WarehouseRepository,
    private val supplierWarehouseRepository: SupplierWarehouseRepository
) {

    fun getAll(page: Int, size: Int): Mono<PagedResult<SupplierResponse>> {
        val safeSize = size.coerceIn(1, 50)
        val offset = page * safeSize
        val content = supplierRepository.findPage(safeSize, offset).map { it.toResponse() }.collectList()
        return Mono.zip(content, supplierRepository.count()).map { tuple ->
            val items = tuple.t1
            val total = tuple.t2
            PagedResult(items, page, safeSize, offset + items.size < total, total)
        }
    }

    fun getById(id: Long): Mono<SupplierResponse> = findEntity(id).map { it.toResponse() }

    fun create(request: SupplierRequest): Mono<SupplierResponse> {
        val supplier = Supplier(name = request.name, contactEmail = request.contactEmail)
        return supplierRepository.save(supplier).map { it.toResponse() }
    }

    fun update(id: Long, request: SupplierRequest): Mono<SupplierResponse> =
        findEntity(id)
            .flatMap { supplier ->
                request.name?.let { supplier.name = it }
                request.contactEmail?.let { supplier.contactEmail = it }
                supplierRepository.save(supplier)
            }
            .map { it.toResponse() }

    fun delete(id: Long): Mono<Void> =
        findEntity(id).flatMap { supplierRepository.delete(it) }

    fun getWarehouses(supplierId: Long): Flux<WarehouseResponse> =
        findEntity(supplierId)
            .flatMapMany { supplierWarehouseRepository.findBySupplierId(supplierId) }
            .flatMap { link -> warehouseRepository.findById(link.warehouseId) }
            .map { WarehouseResponse(it.id, it.name, it.address) }

    fun linkWarehouse(supplierId: Long, warehouseId: Long): Mono<Void> =
        findEntity(supplierId)
            .flatMap { warehouseRepository.findById(warehouseId) }
            .switchIfEmpty(Mono.error(NotFoundException("Склад с ID $warehouseId не найден")))
            .flatMap { supplierWarehouseRepository.save(SupplierWarehouse(supplierId = supplierId, warehouseId = warehouseId)) }
            .then()

    fun unlinkWarehouse(supplierId: Long, warehouseId: Long): Mono<Void> =
        supplierWarehouseRepository.deleteBySupplierIdAndWarehouseId(supplierId, warehouseId).then()

    private fun findEntity(id: Long): Mono<Supplier> =
        supplierRepository.findById(id)
            .switchIfEmpty(Mono.error(NotFoundException("Поставщик с ID $id не найден")))

    private fun Supplier.toResponse() = SupplierResponse(id, name, contactEmail)
}
