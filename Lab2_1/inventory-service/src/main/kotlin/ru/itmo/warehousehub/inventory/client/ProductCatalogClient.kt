package ru.itmo.warehousehub.inventory.client

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import java.math.BigDecimal

@FeignClient(name = "product-service")
interface ProductCatalogClient {

    @GetMapping("/api/products/{id}")
    fun getProduct(@PathVariable("id") id: Long): ProductDto

    @GetMapping("/api/warehouses/{id}")
    fun getWarehouse(@PathVariable("id") id: Long): WarehouseDto
}

data class ProductDto(
    val id: Long?,
    val sku: String?,
    val name: String?,
    val price: BigDecimal?
)

data class WarehouseDto(
    val id: Long?,
    val name: String?,
    val address: String?
)
