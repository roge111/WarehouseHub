package ru.itmo.warehousehub.order

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.HttpStatus
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import ru.itmo.warehousehub.order.client.InventoryClient
import ru.itmo.warehousehub.order.client.ProductClient
import ru.itmo.warehousehub.order.client.ProductDto
import ru.itmo.warehousehub.order.client.ReleaseRequest
import ru.itmo.warehousehub.order.client.ReserveRequest
import ru.itmo.warehousehub.order.client.StockOperationResult
import java.math.BigDecimal

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@Import(OrderIntegrationTest.StubClients::class)
class OrderIntegrationTest(@Autowired val rest: TestRestTemplate) {

    companion object {
        @Container
        @ServiceConnection
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")
    }

    @TestConfiguration
    class StubClients {
        @Bean
        @Primary
        fun productClient(): ProductClient = object : ProductClient {
            override fun getProduct(id: Long) = ProductDto(id, "SKU-$id", "Товар $id", BigDecimal("100.00"))
        }

        @Bean
        @Primary
        fun inventoryClient(): InventoryClient = object : InventoryClient {
            override fun reserve(request: ReserveRequest) =
                StockOperationResult(1L, request.productId, request.quantity, request.quantity)

            override fun release(request: ReleaseRequest) =
                StockOperationResult(request.stockItemId, 1L, request.quantity, 0)
        }
    }

    @Test
    fun `order is created with total calculated from catalog prices`() {
        val response = rest.postForEntity(
            "/api/orders",
            mapOf(
                "customerId" to 1,
                "items" to listOf(mapOf("productId" to 1, "quantity" to 2))
            ),
            Map::class.java
        )
        assertThat(response.statusCode).isEqualTo(HttpStatus.CREATED)
        assertThat(response.body?.get("status")).isEqualTo("CREATED")
        assertThat((response.body?.get("totalAmount") as Number).toDouble()).isEqualTo(200.0)
    }

    @Test
    fun `paginated list exposes total count`() {
        val response = rest.getForEntity("/api/orders?page=0&size=2", Map::class.java)
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.headers.getFirst("X-Total-Count")).isNotNull()
    }

    @Test
    fun `empty items are rejected with readable error`() {
        val response = rest.postForEntity(
            "/api/orders",
            mapOf("customerId" to 1, "items" to emptyList<Any>()),
            Map::class.java
        )
        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.get("error")).isEqualTo("Ошибка валидации")
    }
}
