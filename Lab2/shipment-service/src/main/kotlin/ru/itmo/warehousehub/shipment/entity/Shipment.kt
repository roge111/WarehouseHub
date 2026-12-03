package ru.itmo.warehousehub.shipment.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

enum class ShipmentStatus { PENDING, IN_TRANSIT, DELIVERED }

@Entity
@Table(name = "shipments")
class Shipment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    /** Logical reference to order-service. */
    @Column(name = "order_id", nullable = false, unique = true)
    var orderId: Long = 0

    /** Logical reference to user-service (role COURIER). */
    @Column(name = "courier_id")
    var courierId: Long? = null

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    var status: ShipmentStatus = ShipmentStatus.PENDING

    @Column(name = "dispatched_at")
    var dispatchedAt: LocalDateTime? = null

    @Column(name = "delivered_at")
    var deliveredAt: LocalDateTime? = null

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
}
