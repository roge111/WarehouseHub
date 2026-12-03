package ru.itmo.warehousehub.user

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
class UserIntegrationTest(@Autowired val rest: TestRestTemplate) {

    companion object {
        @Container
        @ServiceConnection
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")
    }

    @Test
    fun `create and fetch user`() {
        val created = rest.postForEntity(
            "/api/users",
            mapOf(
                "email" to "new-user@test.ru",
                "fullName" to "Новый Пользователь",
                "passwordHash" to "secret",
                "role" to "CUSTOMER"
            ),
            Map::class.java
        )
        assertThat(created.statusCode).isEqualTo(HttpStatus.CREATED)
        val id = (created.body?.get("id") as Number).toLong()

        val fetched = rest.getForEntity("/api/users/$id", Map::class.java)
        assertThat(fetched.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(fetched.body?.get("email")).isEqualTo("new-user@test.ru")
    }

    @Test
    fun `list users is paginated and exposes total count`() {
        val response = rest.getForEntity("/api/users?page=0&size=2", Map::class.java)
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.headers.getFirst("X-Total-Count")).isNotNull()
        assertThat((response.body?.get("content") as List<*>).size).isLessThanOrEqualTo(2)
    }

    @Test
    fun `invalid email is rejected with readable error`() {
        val response = rest.postForEntity(
            "/api/users",
            mapOf("email" to "not-an-email", "fullName" to "X", "passwordHash" to "1"),
            Map::class.java
        )
        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.get("error")).isEqualTo("Ошибка валидации")
    }
}
