package ru.itmo.warehousehub.shipment.service

import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import ru.itmo.warehousehub.shipment.dto.PagedResult
import ru.itmo.warehousehub.shipment.dto.ShipmentRequest
import ru.itmo.warehousehub.shipment.dto.ShipmentResponse
import ru.itmo.warehousehub.shipment.entity.ShipmentStatus

/**
 * Reactive facade over blocking JPA operations (Reactor + Spring Data JPA).
 */
@Service
class ShipmentService(private val blocking: ShipmentBlockingOperations) {

    fun getAll(page: Int, size: Int): Mono<PagedResult<ShipmentResponse>> =
        blocking { blocking.getAll(page, size) }

    fun getById(id: Long): Mono<ShipmentResponse> =
        blocking { blocking.getById(id) }

    fun create(request: ShipmentRequest): Mono<ShipmentResponse> =
        blocking { blocking.create(request) }

    fun updateCourier(id: Long, courierId: Long?): Mono<ShipmentResponse> =
        blocking { blocking.updateCourier(id, courierId) }

    fun updateStatus(id: Long, status: ShipmentStatus): Mono<ShipmentResponse> =
        blocking { blocking.updateStatus(id, status) }

    fun delete(id: Long): Mono<Void> =
        Mono.fromCallable { blocking.delete(id) }.subscribeOn(Schedulers.boundedElastic()).then()

    private fun <T : Any> blocking(block: () -> T): Mono<T> =
        Mono.fromCallable(block).subscribeOn(Schedulers.boundedElastic())
}
