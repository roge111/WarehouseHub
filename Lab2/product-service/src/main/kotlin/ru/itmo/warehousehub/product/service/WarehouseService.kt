package ru.itmo.warehousehub.product.service

import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import ru.itmo.warehousehub.product.dto.PagedResult
import ru.itmo.warehousehub.product.dto.WarehouseRequest
import ru.itmo.warehousehub.product.dto.WarehouseResponse
import ru.itmo.warehousehub.product.entity.Warehouse
import ru.itmo.warehousehub.product.exception.NotFoundException
import ru.itmo.warehousehub.product.repository.WarehouseRepository

@Service
class WarehouseService(private val warehouseRepository: WarehouseRepository) {

    fun getAll(page: Int, size: Int): Mono<PagedResult<WarehouseResponse>> {
        val safeSize = size.coerceIn(1, 50)
        val offset = page * safeSize
        val content = warehouseRepository.findPage(safeSize, offset).map { it.toResponse() }.collectList()
        return Mono.zip(content, warehouseRepository.count()).map { tuple ->
            val items = tuple.t1
            val total = tuple.t2
            PagedResult(items, page, safeSize, offset + items.size < total, total)
        }
    }

    fun getById(id: Long): Mono<WarehouseResponse> = findEntity(id).map { it.toResponse() }

    fun create(request: WarehouseRequest): Mono<WarehouseResponse> {
        val warehouse = Warehouse(name = request.name, address = request.address)
        return warehouseRepository.save(warehouse).map { it.toResponse() }
    }

    fun update(id: Long, request: WarehouseRequest): Mono<WarehouseResponse> =
        findEntity(id)
            .flatMap { warehouse ->
                request.name?.let { warehouse.name = it }
                request.address?.let { warehouse.address = it }
                warehouseRepository.save(warehouse)
            }
            .map { it.toResponse() }

    fun delete(id: Long): Mono<Void> =
        findEntity(id).flatMap { warehouseRepository.delete(it) }

    private fun findEntity(id: Long): Mono<Warehouse> =
        warehouseRepository.findById(id)
            .switchIfEmpty(Mono.error(NotFoundException("Склад с ID $id не найден")))

    private fun Warehouse.toResponse() = WarehouseResponse(id, name, address)
}
