package ru.itmo.warehousehub.service

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import ru.itmo.warehousehub.dto.ShipmentRequest
import ru.itmo.warehousehub.dto.ShipmentResponse
import ru.itmo.warehousehub.entity.Shipment
import ru.itmo.warehousehub.entity.ShipmentStatus
import ru.itmo.warehousehub.entity.UserRole
import ru.itmo.warehousehub.exception.BadRequestException
import ru.itmo.warehousehub.exception.NotFoundException
import ru.itmo.warehousehub.repository.OrderRepository
import ru.itmo.warehousehub.repository.ShipmentRepository
import ru.itmo.warehousehub.repository.UserRepository
import java.time.LocalDateTime

@Service
class ShipmentService(
    private val shipmentRepository: ShipmentRepository,
    private val orderRepository: OrderRepository,
    private val userRepository: UserRepository
) {
    fun getAllShipments(pageable: Pageable): Page<ShipmentResponse> =
        shipmentRepository.findAll(pageable).map { it.toResponse() }

    fun getShipment(id: Long): ShipmentResponse =
        findEntity(id).toResponse()

    fun createShipment(request: ShipmentRequest): ShipmentResponse {
        val orderId = request.orderId
            ?: throw BadRequestException("Не указан заказ (orderId)")
        val order = orderRepository.findById(orderId).orElseThrow {
            NotFoundException("Заказ с ID $orderId не найден")
        }
        val shipment = Shipment()
        shipment.order = order
        shipment.status = request.status ?: ShipmentStatus.PENDING
        request.courierId?.let { shipment.courier = findCourier(it) }
        return shipmentRepository.save(shipment).toResponse()
    }

    fun updateCourier(id: Long, courierId: Long?): ShipmentResponse {
        val shipment = findEntity(id)
        shipment.courier = courierId?.let { findCourier(it) }
        return shipmentRepository.save(shipment).toResponse()
    }

    // Транзакция: при смене статуса проставляются отметки времени отправки/доставки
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

    fun deleteShipment(id: Long) {
        shipmentRepository.delete(findEntity(id))
    }

    private fun findCourier(courierId: Long) =
        userRepository.findById(courierId).orElseThrow {
            NotFoundException("Курьер с ID $courierId не найден")
        }.also {
            if (it.role != UserRole.COURIER) {
                throw BadRequestException("Пользователь с ID $courierId не является курьером")
            }
        }

    private fun findEntity(id: Long): Shipment =
        shipmentRepository.findById(id).orElseThrow {
            NotFoundException("Отгрузка с ID $id не найдена")
        }

    private fun Shipment.toResponse() = ShipmentResponse(
        id = id,
        orderId = order.id,
        courierId = courier?.id,
        status = status.name,
        dispatchedAt = dispatchedAt,
        deliveredAt = deliveredAt
    )
}
