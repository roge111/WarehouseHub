package ru.itmo.warehousehub.inventory.entity

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import jakarta.validation.constraints.Min
import java.time.LocalDateTime

enum class MovementReason {
    ORDER_RESERVE,
    ORDER_RELEASE,
    ORDER_SHIP,
    SUPPLY,
    CANCEL,
    RETURN
}

/**
 * Stock of one product on one warehouse. This is effectively a Many-to-Many
 * relation between (logical) Product and Warehouse with extra columns.
 */
@Entity
@Table(name = "stock_items")
class StockItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    @Column(name = "product_id", nullable = false)
    var productId: Long = 0

    @Column(name = "warehouse_id", nullable = false)
    var warehouseId: Long = 0

    @field:Min(0, message = "Количество не может быть отрицательным")
    @Column(nullable = false)
    var quantity: Int = 0

    @field:Min(0, message = "Резерв не может быть отрицательным")
    @Column(nullable = false)
    var reserved: Int = 0

    @OneToMany(mappedBy = "stockItem", cascade = [CascadeType.ALL], orphanRemoval = true)
    var movements: MutableList<StockMovement> = mutableListOf()

    val available: Int
        get() = quantity - reserved
}

@Entity
@Table(name = "stock_movements")
class StockMovement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    @ManyToOne
    @JoinColumn(name = "stock_item_id", nullable = false)
    lateinit var stockItem: StockItem

    @Column(nullable = false)
    var delta: Int = 0

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 64)
    var reason: MovementReason = MovementReason.SUPPLY

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
}
