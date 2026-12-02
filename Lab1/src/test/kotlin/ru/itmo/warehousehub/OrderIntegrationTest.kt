package ru.itmo.warehousehub

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class OrderIntegrationTest(@Autowired val rest: TestRestTemplate) {

    companion object {
        @Container
        @ServiceConnection
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")

        private val MAPPER = ObjectMapper()
    }

    private fun fetchList(url: String): List<Map<String, Any?>> {
        val resp = rest.getForEntity(url, String::class.java)
        if (!resp.statusCode.is2xxSuccessful) {
            throw AssertionError("GET $url вернул ${resp.statusCode.value()}, тело: ${resp.body}")
        }
        val node = MAPPER.readTree(resp.body)
        val array = if (node.isArray) node
        else node.fieldNames().asSequence().map { node.get(it) }.firstOrNull { it.isArray }
        assertThat(array).withFailMessage("GET $url вернул неожиданную структуру: ${resp.body}").isNotNull()
        return array!!.map { MAPPER.convertValue(it, object : TypeReference<Map<String, Any?>>() {}) }
    }

    private fun fetchObject(url: String): Map<String, Any?> {
        val resp = rest.getForEntity(url, String::class.java)
        if (!resp.statusCode.is2xxSuccessful) {
            throw AssertionError("GET $url вернул ${resp.statusCode.value()}, тело: ${resp.body}")
        }
        return MAPPER.convertValue(MAPPER.readTree(resp.body), object : TypeReference<Map<String, Any?>>() {})
    }

    @Test
    fun `order reserves stock and total is calculated`() {
        // Сид V3: первый пользователь — CUSTOMER (ivan@test.ru)
        val customerId = 1L

        // Берём любой свободный остаток из сид-данных
        val stockItems = fetchList("/api/stock-items")
        assertThat(stockItems).withFailMessage("Сид не создал ни одного остатка").isNotEmpty()
        val stock = stockItems.first { ((it["reserved"] as? Number)?.toInt() ?: 0) == 0 }
        val stockId = (stock["id"] as Number).toLong()
        val productId = when (val pid = stock["productId"]) {
            is Number -> pid.toLong()
            is Map<*, *> -> (pid["id"] as Number).toLong()
            else -> throw AssertionError("Не удалось прочитать productId из ответа: $stock")
        }
        val available = (stock["quantity"] as Number).toInt()
        assertThat(available).withFailMessage("Свободного остатка нет: $stock").isGreaterThan(0)

        // Цена товара — для ожидаемой суммы заказа
        val product = fetchObject("/api/products/$productId")
        val price = when (val p = product["price"]) {
            is Number -> p.toDouble()
            else -> throw AssertionError("Не удалось прочитать price из ответа: $product")
        }

        val qty = minOf(3, available)

        val order = rest.postForEntity(
            "/api/orders",
            mapOf("customerId" to customerId, "items" to listOf(mapOf("productId" to productId, "quantity" to qty))),
            Map::class.java
        )
        assertThat(order.statusCode.value())
            .withFailMessage("Создание заказа: ${order.statusCode.value()}, тело: ${order.body}").isEqualTo(201)
        val status = order.body?.get("status")
        assertThat(status).withFailMessage("В ответе нет status: ${order.body}").isNotNull()
        assertThat(status).isEqualTo("CREATED")
        val total = order.body?.get("totalAmount")
        assertThat(total).withFailMessage("В ответе нет totalAmount: ${order.body}").isNotNull()
        assertThat((total as Number).toDouble()).isEqualTo(price * qty)

        // Резерв наложен: количество не изменилось, резерв вырос
        val after = fetchObject("/api/stock-items/$stockId")
        assertThat((after["quantity"] as Number).toInt()).isEqualTo(available)
        assertThat((after["reserved"] as Number).toInt()).isEqualTo(qty)

        // Заказ сверх свободного остатка отклонён
        val fail = rest.postForEntity(
            "/api/orders",
            mapOf("customerId" to customerId, "items" to listOf(mapOf("productId" to productId, "quantity" to available + 100))),
            Map::class.java
        )
        assertThat(fail.statusCode.is4xxClientError)
            .withFailMessage("Заказ ${available + 100} шт. при остатке $available не был отклонён: ${fail.body}").isTrue()
    }
}
