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

/**
 * Интеграционный тест оформления заказа.
 *
 * Проверяет главный сценарий работы склада целиком, через реальный HTTP:
 *   1. берём свободный остаток из сид-данных;
 *   2. создаём заказ через POST /api/orders;
 *   3. убеждаемся, что сумма посчитана сервером по цене каталога;
 *   4. проверяем, что на остаток наложен резерв, а физическое количество не изменилось;
 *   5. убеждаемся, что заказ сверх свободного остатка отклоняется.
 *
 * Приложение поднимается целиком (@SpringBootTest), база — настоящий PostgreSQL
 * в контейнере (Testcontainers), ни один слой не замокан.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class OrderIntegrationTest(@Autowired val rest: TestRestTemplate) {

    companion object {
        /**
         * Своё окружение на весь тестовый класс: отдельный PostgreSQL 16 в Docker.
         * @ServiceConnection подставляет его адрес/порт/пароль в datasource автоматически,
         * поэтому основная база приложения (localhost:5433) не затрагивается.
         * Контейнер поднимается один раз на класс, а не на каждый тест.
         */
        @Container
        @ServiceConnection
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer("postgres:16")

        private val MAPPER = ObjectMapper()
    }

    /**
     * GET-запрос с разбором ответа в список объектов.
     *
     * Приложение может вернуть как голый JSON-массив, так и массив, завёрнутый
     * в объект (например, {"items": [...]} при пагинации) — во втором случае
     * берём первый вложенный массив, чтобы тест не падал из-за мелочей формата.
     *
     * @throws AssertionError с понятным сообщением, если статус не 2xx
     *         или в ответе нет ни одного массива.
     */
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

    /**
     * GET-запрос с разбором ответа в один объект.
     * Отличается от [fetchList] только тем, что не ищет массив внутри объекта.
     */
    private fun fetchObject(url: String): Map<String, Any?> {
        val resp = rest.getForEntity(url, String::class.java)
        if (!resp.statusCode.is2xxSuccessful) {
            throw AssertionError("GET $url вернул ${resp.statusCode.value()}, тело: ${resp.body}")
        }
        return MAPPER.convertValue(MAPPER.readTree(resp.body), object : TypeReference<Map<String, Any?>>() {})
    }

    /**
     * Сценарий: заказ резервирует свободный остаток, сумма считается на сервере,
     * перезаказ сверх свободного отклоняется.
     *
     * Тест не хардкодит товар: id и цена читаются из API, поэтому прогон не сломается,
     * если поменяю сид-данные (добавлю товары, поправлю цены).
     */
    @Test
    fun `order reserves stock and total is calculated`() {
        // Сид V3 создаёт первого пользователя ivan@test.ru с ролью CUSTOMER — его id равен 1
        val customerId = 1L

        // --- Шаг 1: выбираем свободный остаток из сид-данных через реальный API ---
        val stockItems = fetchList("/api/stock-items")
        assertThat(stockItems).withFailMessage("Сид не создал ни одного остатка").isNotEmpty()

        // Берём первый остаток, на который ещё никто не претендовал (reserved == 0)
        val stock = stockItems.first { ((it["reserved"] as? Number)?.toInt() ?: 0) == 0 }
        val stockId = (stock["id"] as Number).toLong()

        // productId может прийти как числом, так и вложенным объектом ("productId": {"id": 7, ...})
        // — обрабатываем оба варианта, иначе тест ломается от формы ответа, а не от логики
        val productId = when (val pid = stock["productId"]) {
            is Number -> pid.toLong()
            is Map<*, *> -> (pid["id"] as Number).toLong()
            else -> throw AssertionError("Не удалось прочитать productId из ответа: $stock")
        }

        // quantity — физическое количество на складе
        val available = (stock["quantity"] as Number).toInt()
        assertThat(available).withFailMessage("Свободного остатка нет: $stock").isGreaterThan(0)

        // --- Шаг 2: цена товара из каталога — для ожидаемой суммы заказа ---
        // Читаем через API, а не константой: сумма должна считаться по актуальной цене каталога
        val product = fetchObject("/api/products/$productId")
        val price = when (val p = product["price"]) {
            is Number -> p.toDouble()
            else -> throw AssertionError("Не удалось прочитать price из ответа: $product")
        }

        // Хотим 3 штуки, но не больше, чем есть в наличии
        val qty = minOf(3, available)

        // --- Шаг 3: создаём заказ одним запросом: заказ + список позиций (OrderItem) ---
        val orderRequest = mapOf(
            "customerId" to customerId,
            "items" to listOf(mapOf("productId" to productId, "quantity" to qty))
        )
        val order = rest.postForEntity("/api/orders", orderRequest, Map::class.java)

        // Заказ создан
        assertThat(order.statusCode.value())
            .withFailMessage("Создание заказа: ${order.statusCode.value()}, тело: ${order.body}").isEqualTo(201)

        // Начальный статус — CREATED
        val status = order.body?.get("status")
        assertThat(status).withFailMessage("В ответе нет status: ${order.body}").isNotNull()
        assertThat(status).isEqualTo("CREATED")

        // Сумма посчитана сервером по цене каталога, а не взята от клиента
        val total = order.body?.get("totalAmount")
        assertThat(total).withFailMessage("В ответе нет totalAmount: ${order.body}").isNotNull()
        assertThat((total as Number).toDouble()).isEqualTo(price * qty)

        // --- Шаг 4: резерв наложен корректно ---
        val after = fetchObject("/api/stock-items/$stockId")
        // физическое количество не изменилось: товар остался на складе
        assertThat((after["quantity"] as Number).toInt()).isEqualTo(available)
        // резерв вырос ровно на величину заказа: свободно = quantity - reserved
        assertThat((after["reserved"] as Number).toInt()).isEqualTo(qty)

        // --- Шаг 5: негативный сценарий — перезаказ сверх свободного остатка ---
        val failRequest = mapOf(
            "customerId" to customerId,
            "items" to listOf(mapOf("productId" to productId, "quantity" to available + 100))
        )
        val fail = rest.postForEntity("/api/orders", failRequest, Map::class.java)

        // Заказ сверх свободного остатка должен быть отклонён (4xx); конкретный код не важен
        assertThat(fail.statusCode.is4xxClientError)
            .withFailMessage("Заказ ${available + 100} шт. при остатке $available не был отклонён: ${fail.body}")
            .isTrue()
    }
}
