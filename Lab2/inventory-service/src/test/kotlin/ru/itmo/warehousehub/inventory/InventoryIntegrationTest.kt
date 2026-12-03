package ru.itmo.warehousehub.inventory

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.HttpStatus
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class InventoryIntegrationTest(@Autowired val rest: TestRestTemplate) {

    companion object {
        @Container
        @ServiceConnection
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")
    }

    @Test
    fun `reserve increases reserved quantity atomically`() {
        // seed: product 1 has 100 available on warehouse 1
        val before = rest.getForEntity("/api/stock-items/1", Map::class.java)
        val reservedBefore = (before.body?.get("reserved") as Number).toInt()

        val reserve = rest.postForEntity(
            "/api/stock/reserve",
            mapOf("productId" to 1, "quantity" to 5),
            Map::class.java
        )
        assertThat(reserve.statusCode).isEqualTo(HttpStatus.OK)

        val after = rest.getForEntity("/api/stock-items/1", Map::class.java)
        val reservedAfter = (after.body?.get("reserved") as Number).toInt()
        assertThat(reservedAfter).isEqualTo(reservedBefore + 5)
    }

    @Test
    fun `reserve over available stock is rejected`() {
        val response = rest.postForEntity(
            "/api/stock/reserve",
            mapOf("productId" to 1, "quantity" to 100_000),
            Map::class.java
        )
        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.get("error")).isEqualTo("Некорректный запрос")
    }

    @Test
    fun `paginated list exposes total count`() {
        val response = rest.getForEntity("/api/stock-items?page=0&size=2", Map::class.java)
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.headers.getFirst("X-Total-Count")).isNotNull()
    }
}
