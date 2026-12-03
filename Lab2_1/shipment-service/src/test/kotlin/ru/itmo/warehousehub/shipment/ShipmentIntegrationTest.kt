package ru.itmo.warehousehub.shipment

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import ru.itmo.warehousehub.shipment.client.OrderClient
import ru.itmo.warehousehub.shipment.client.OrderDto
import ru.itmo.warehousehub.shipment.client.UserClient
import ru.itmo.warehousehub.shipment.client.UserDto
import java.math.BigDecimal
import java.time.LocalDateTime

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(ShipmentIntegrationTest.StubClients::class)
class ShipmentIntegrationTest {

    companion object {
        @Container
        @ServiceConnection
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")
    }

    @TestConfiguration
    class StubClients {
        @Bean
        @Primary
        fun orderClient(): OrderClient = object : OrderClient {
            override fun getOrder(id: Long) =
                OrderDto(id, 1L, "CREATED", BigDecimal("100.00"), LocalDateTime.now())
        }

        @Bean
        @Primary
        fun userClient(): UserClient = object : UserClient {
            override fun getUser(id: Long) =
                UserDto(id, "courier@test.ru", "Олег Курьеров", "COURIER", LocalDateTime.now())
        }
    }

    @Value("\${local.server.port}")
    var port: Int = 0

    private val client: WebTestClient
        get() = WebTestClient.bindToServer().baseUrl("http://localhost:$port").build()

    @Test
    fun `create shipment and move it to delivered`() {
        val created = client.post().uri("/api/shipments")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("orderId" to 1, "courierId" to 3))
            .exchange()
            .expectStatus().isCreated
            .expectBody(Map::class.java)
            .returnResult().responseBody!!
        val id = (created["id"] as Number).toLong()

        client.put().uri("/api/shipments/$id/status?status=IN_TRANSIT")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.status").isEqualTo("IN_TRANSIT")
            .jsonPath("$.dispatchedAt").isNotEmpty

        client.put().uri("/api/shipments/$id/status?status=DELIVERED")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.status").isEqualTo("DELIVERED")
            .jsonPath("$.deliveredAt").isNotEmpty
    }

    @Test
    fun `paginated list exposes total count`() {
        client.get().uri("/api/shipments?page=0&size=2")
            .exchange()
            .expectStatus().isOk
            .expectHeader().exists("X-Total-Count")
            .expectBody().jsonPath("$.content").isArray
    }
}
