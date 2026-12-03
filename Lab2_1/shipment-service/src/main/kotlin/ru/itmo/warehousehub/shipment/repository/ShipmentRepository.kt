package ru.itmo.warehousehub.shipment.repository

import org.springframework.data.jpa.repository.JpaRepository
import ru.itmo.warehousehub.shipment.entity.Shipment

interface ShipmentRepository : JpaRepository<Shipment, Long> {
    fun findByOrderId(orderId: Long): Shipment?
}
