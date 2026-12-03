package ru.itmo.warehousehub.shipment.service

import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.itmo.warehousehub.shipment.client.OrderClient
import ru.itmo.warehousehub.shipment.client.UserClient
import ru.itmo.warehousehub.shipment.dto.PagedResult
import ru.itmo.warehousehub.shipment.dto.ShipmentRequest
import ru.itmo.warehousehub.shipment.dto.ShipmentResponse
import ru.itmo.warehousehub.shipment.entity.Shipment
import ru.itmo.warehousehub.shipment.entity.ShipmentStatus
import ru.itmo.warehousehub.shipment.exception.BadRequestException
import ru.itmo.warehousehub.shipment.exception.NotFoundException
import ru.itmo.warehousehub.shipment.repository.ShipmentRepository
import java.time.LocalDateTime

/**
 * Blocking JPA + Feign operations. They are always invoked from the reactive
 * layer on Schedulers.boundedElastic(), so the event loop is never blocked.
 */
@Service
class ShipmentBlockingOperations(
    private val shipmentRepository: ShipmentRepository,
    private val orderClient: OrderClient,
    private val userClient: UserClient
) {

    fun getAll(page: Int, size: Int): PagedResult<ShipmentResponse> {
        val safeSize = size.coerceIn(1, 50)
        val result = shipmentRepository.findAll(PageRequest.of(page, safeSize, Sort.by("id")))
        return PagedResult(
            content = result.content.map { it.toResponse() },
            page = result.number,
            size = result.size,
            hasNext = result.hasNext(),
            total = result.totalElements
        )
    }

    fun getById(id: Long): ShipmentResponse = findEntity(id).toResponse()

    fun create(request: ShipmentRequest): ShipmentResponse {
        val orderId = request.orderId ?: throw BadRequestException("Не указан заказ (orderId)")
        // Feign call to order-service validates that the order exists.
        orderClient.getOrder(orderId)

        val shipment = Shipment()
        shipment.orderId = orderId
        shipment.status = request.status ?: ShipmentStatus.PENDING
        request.courierId?.let { courierId ->
            validateCourier(courierId)
            shipment.courierId = courierId
        }
        return shipmentRepository.save(shipment).toResponse()
    }

    @Transactional
    fun updateCourier(id: Long, courierId: Long?): ShipmentResponse {
        val shipment = findEntity(id)
        if (courierId != null) validateCourier(courierId)
        shipment.courierId = courierId
        return shipmentRepository.save(shipment).toResponse()
    }

    @Transactional
    fun updateStatus(id: Long, status: ShipmentStatus): ShipmentResponse {
        val shipment = findEntity(id)
        shipment.status = status
        if (status == ShipmentStatus.IN_TRANSIT && shipment.dispatchedAt == null) {
            shipment.dispatchedAt = LocalDateTime.now()
        }
        if (status == ShipmentStatus.DELIVERED) {
            shipment.deliveredAt = LocalDateTime.now()
        }
        return shipmentRepository.save(shipment).toResponse()
    }

    fun delete(id: Long) {
        shipmentRepository.delete(findEntity(id))
    }

    private fun validateCourier(courierId: Long) {
        val user = userClient.getUser(courierId)
        if (user.role != "COURIER") {
            throw BadRequestException("Пользователь с ID $courierId не является курьером")
        }
    }

    private fun findEntity(id: Long): Shipment =
        shipmentRepository.findById(id).orElseThrow { NotFoundException("Отгрузка с ID $id не найдена") }

    private fun Shipment.toResponse() = ShipmentResponse(
        id = id,
        orderId = orderId,
        courierId = courierId,
        status = status.name,
        dispatchedAt = dispatchedAt,
        deliveredAt = deliveredAt
    )
}
