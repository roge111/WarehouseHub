package ru.itmo.warehousehub.product.repository

import org.springframework.data.r2dbc.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.data.repository.reactive.ReactiveCrudRepository
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import ru.itmo.warehousehub.product.entity.Product
import ru.itmo.warehousehub.product.entity.Supplier
import ru.itmo.warehousehub.product.entity.SupplierProduct
import ru.itmo.warehousehub.product.entity.SupplierWarehouse
import ru.itmo.warehousehub.product.entity.Warehouse

interface ProductRepository : ReactiveCrudRepository<Product, Long> {
    @Query("SELECT * FROM products ORDER BY id LIMIT :limit OFFSET :offset")
    fun findPage(@Param("limit") limit: Int, @Param("offset") offset: Int): Flux<Product>

    @Query("SELECT * FROM products WHERE id > :afterId ORDER BY id LIMIT :limit")
    fun findAfter(@Param("afterId") afterId: Long, @Param("limit") limit: Int): Flux<Product>

    fun findBySku(sku: String): Mono<Product>
}

interface SupplierRepository : ReactiveCrudRepository<Supplier, Long> {
    @Query("SELECT * FROM suppliers ORDER BY id LIMIT :limit OFFSET :offset")
    fun findPage(@Param("limit") limit: Int, @Param("offset") offset: Int): Flux<Supplier>
}

interface WarehouseRepository : ReactiveCrudRepository<Warehouse, Long> {
    @Query("SELECT * FROM warehouses ORDER BY id LIMIT :limit OFFSET :offset")
    fun findPage(@Param("limit") limit: Int, @Param("offset") offset: Int): Flux<Warehouse>
}

interface SupplierProductRepository : ReactiveCrudRepository<SupplierProduct, Long> {
    @Query("SELECT * FROM supplier_products ORDER BY id LIMIT :limit OFFSET :offset")
    fun findPage(@Param("limit") limit: Int, @Param("offset") offset: Int): Flux<SupplierProduct>

    fun findBySupplierId(supplierId: Long): Flux<SupplierProduct>
}

interface SupplierWarehouseRepository : ReactiveCrudRepository<SupplierWarehouse, Long> {
    fun findBySupplierId(supplierId: Long): Flux<SupplierWarehouse>

    fun deleteBySupplierIdAndWarehouseId(supplierId: Long, warehouseId: Long): Mono<Long>
}
