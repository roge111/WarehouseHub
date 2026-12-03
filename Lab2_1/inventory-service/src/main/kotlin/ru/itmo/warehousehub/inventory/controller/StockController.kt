package ru.itmo.warehousehub.inventory.controller

import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import ru.itmo.warehousehub.inventory.dto.ReleaseRequest
import ru.itmo.warehousehub.inventory.dto.ReserveRequest
import ru.itmo.warehousehub.inventory.dto.ShipRequest
import ru.itmo.warehousehub.inventory.dto.StockOperationResponse
import ru.itmo.warehousehub.inventory.service.StockReservationService

/** Internal stock operations used by order-service and shipment-service via Feign. */
@RestController
@RequestMapping("/api/stock")
class StockController(private val stockReservationService: StockReservationService) {

    @PostMapping("/reserve")
    fun reserve(@Valid @RequestBody request: ReserveRequest): ResponseEntity<StockOperationResponse> =
        ResponseEntity.ok(stockReservationService.reserve(request))

    @PostMapping("/release")
    fun release(@Valid @RequestBody request: ReleaseRequest): ResponseEntity<StockOperationResponse> =
        ResponseEntity.ok(stockReservationService.release(request))

    @PostMapping("/ship")
    fun ship(@Valid @RequestBody request: ShipRequest): ResponseEntity<StockOperationResponse> =
        ResponseEntity.ok(stockReservationService.ship(request))
}
