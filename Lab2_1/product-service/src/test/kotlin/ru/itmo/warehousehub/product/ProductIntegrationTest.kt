package ru.itmo.warehousehub.product

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.reactive.server.WebTestClient
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ProductIntegrationTest {

    companion object {
        @Container
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")

        @JvmStatic
        @DynamicPropertySource
        fun databaseProperties(registry: DynamicPropertyRegistry) {
            // R2DBC for the application
            registry.add("spring.r2dbc.url") {
                "r2dbc:postgresql://${postgres.host}:${postgres.firstMappedPort}/${postgres.databaseName}"
            }
            registry.add("spring.r2dbc.username") { postgres.username }
            registry.add("spring.r2dbc.password") { postgres.password }
            // JDBC for Flyway
            registry.add("spring.datasource.url") {
                "jdbc:postgresql://${postgres.host}:${postgres.firstMappedPort}/${postgres.databaseName}"
            }
            registry.add("spring.datasource.username") { postgres.username }
            registry.add("spring.datasource.password") { postgres.password }
            // Flyway uses its own JDBC connection
            registry.add("spring.flyway.url") {
                "jdbc:postgresql://${postgres.host}:${postgres.firstMappedPort}/${postgres.databaseName}"
            }
            registry.add("spring.flyway.user") { postgres.username }
            registry.add("spring.flyway.password") { postgres.password }
        }
    }

    @Value("\${local.server.port}")
    var port: Int = 0

    private val client: WebTestClient
        get() = WebTestClient.bindToServer().baseUrl("http://localhost:$port").build()

    @Test
    fun `create product and read it back`() {
        val created = client.post().uri("/api/products")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("sku" to "TEST-1", "name" to "Тестовый товар", "price" to 99.90))
            .exchange()
            .expectStatus().isCreated
            .expectBody(Map::class.java)
            .returnResult().responseBody!!

        val id = (created["id"] as Number).toLong()

        client.get().uri("/api/products/$id")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.sku").isEqualTo("TEST-1")
    }

    @Test
    fun `paginated list exposes total count header`() {
        client.get().uri("/api/products?page=0&size=2")
            .exchange()
            .expectStatus().isOk
            .expectHeader().exists("X-Total-Count")
            .expectBody()
            .jsonPath("$.content").isArray
    }

    @Test
    fun `scroll endpoint returns cursor without total`() {
        client.get().uri("/api/products/scroll?after=0&limit=2")
            .exchange()
            .expectStatus().isOk
            .expectHeader().exists("X-Next-After")
            .expectBody().jsonPath("$").isArray
    }
}
