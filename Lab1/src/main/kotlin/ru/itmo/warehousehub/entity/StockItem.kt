package ru.itmo.warehousehub.entity

import jakarta.persistence.*
import jakarta.validation.constraints.Min

@Entity
@Table(name = "stock_items")
class StockItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    // Many-to-One к Product
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    lateinit var product: Product

    // Many-to-One к Warehouse
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_id", nullable = false)
    lateinit var warehouse: Warehouse

    @field:Min(0, message = "Количество не может быть отрицательным")
    @Column(nullable = false)
    var quantity: Int = 0

    @field:Min(0, message = "Резерв не может быть отрицательным")
    @Column(nullable = false)
    var reserved: Int = 0
}
