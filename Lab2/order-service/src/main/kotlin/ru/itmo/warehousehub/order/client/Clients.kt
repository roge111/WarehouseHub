package ru.itmo.warehousehub.order.client

import org.springframework.cloud.openfeign.FallbackFactory
import org.springframework.cloud.openfeign.FeignClient
import org.springframework.stereotype.Component
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import ru.itmo.warehousehub.order.exception.ServiceUnavailableException
import java.math.BigDecimal

data class ProductDto(
    val id: Long?,
    val sku: String?,
    val name: String?,
    val price: BigDecimal?
)

data class ReserveRequest(
    val productId: Long,
    val quantity: Int
)

data class ReleaseRequest(
    val stockItemId: Long,
    val quantity: Int
)

data class StockOperationResult(
    val stockItemId: Long?,
    val productId: Long?,
    val quantity: Int?,
    val reserved: Int?
)

@FeignClient(name = "product-service", primary = false, fallbackFactory = ProductClientFallbackFactory::class)
interface ProductClient {
    @GetMapping("/api/products/{id}")
    fun getProduct(@PathVariable("id") id: Long): ProductDto
}

@FeignClient(name = "inventory-service", primary = false, fallbackFactory = InventoryClientFallbackFactory::class)
interface InventoryClient {
    @PostMapping("/api/stock/reserve")
    fun reserve(@RequestBody request: ReserveRequest): StockOperationResult

    @PostMapping("/api/stock/release")
    fun release(@RequestBody request: ReleaseRequest): StockOperationResult
}

@Component
class ProductClientFallbackFactory : FallbackFactory<ProductClient> {
    override fun create(cause: Throwable?): ProductClient = object : ProductClient {
        override fun getProduct(id: Long): ProductDto =
            throw ServiceUnavailableException(
                "Сервис каталога временно недоступен (товар $id): ${cause?.message ?: "circuit breaker открыт"}"
            )
    }
}

@Component
class InventoryClientFallbackFactory : FallbackFactory<InventoryClient> {
    override fun create(cause: Throwable?): InventoryClient = object : InventoryClient {
        override fun reserve(request: ReserveRequest): StockOperationResult =
            throw ServiceUnavailableException(
                "Сервис остатков временно недоступен (товар ${request.productId}): ${cause?.message ?: "circuit breaker открыт"}"
            )

        override fun release(request: ReleaseRequest): StockOperationResult =
            throw ServiceUnavailableException(
                "Сервис остатков временно недоступен (компенсация остатка ${request.stockItemId}): ${cause?.message ?: "circuit breaker открыт"}"
            )
    }
}
