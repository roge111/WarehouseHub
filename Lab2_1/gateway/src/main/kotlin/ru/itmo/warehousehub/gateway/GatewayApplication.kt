package ru.itmo.warehousehub.gateway

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.cloud.gateway.route.RouteLocator
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@SpringBootApplication
class GatewayApplication

fun main(args: Array<String>) {
    runApplication<GatewayApplication>(*args)
}

/**
 * Single entry point. Every public API is routed through Eureka (lb://) so the
 * gateway does not need to know concrete hosts or ports.
 */
@Configuration
class GatewayRoutes {

    @Bean
    fun warehouseRoutes(builder: RouteLocatorBuilder): RouteLocator = builder.routes()
        // ---- business API ----
        .route("user-service") { r -> r.path("/api/users/**").uri("lb://user-service") }
        .route("product-service") { r ->
            r.path("/api/products/**", "/api/suppliers/**", "/api/supplier-products/**", "/api/warehouses/**")
                .uri("lb://product-service")
        }
        .route("inventory-service") { r ->
            r.path("/api/stock-items/**", "/api/stock/**", "/api/stock-movements/**")
                .uri("lb://inventory-service")
        }
        .route("order-service") { r -> r.path("/api/orders/**", "/api/order-items/**").uri("lb://order-service") }
        .route("shipment-service") { r -> r.path("/api/shipments/**").uri("lb://shipment-service") }
        // ---- aggregated OpenAPI docs (proxied so Swagger UI in the browser can reach them) ----
        .route("user-docs") { r ->
            r.path("/user-service/v3/api-docs")
                .filters { f -> f.setPath("/v3/api-docs") }
                .uri("lb://user-service")
        }
        .route("product-docs") { r ->
            r.path("/product-service/v3/api-docs")
                .filters { f -> f.setPath("/v3/api-docs") }
                .uri("lb://product-service")
        }
        .route("inventory-docs") { r ->
            r.path("/inventory-service/v3/api-docs")
                .filters { f -> f.setPath("/v3/api-docs") }
                .uri("lb://inventory-service")
        }
        .route("order-docs") { r ->
            r.path("/order-service/v3/api-docs")
                .filters { f -> f.setPath("/v3/api-docs") }
                .uri("lb://order-service")
        }
        .route("shipment-docs") { r ->
            r.path("/shipment-service/v3/api-docs")
                .filters { f -> f.setPath("/v3/api-docs") }
                .uri("lb://shipment-service")
        }
        .build()
}
