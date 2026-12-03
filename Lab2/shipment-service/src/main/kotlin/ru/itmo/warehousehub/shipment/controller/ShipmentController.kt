package ru.itmo.warehousehub.shipment.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import reactor.core.publisher.Mono
import ru.itmo.warehousehub.shipment.dto.PageResponse
import ru.itmo.warehousehub.shipment.dto.ShipmentRequest
import ru.itmo.warehousehub.shipment.dto.ShipmentResponse
import ru.itmo.warehousehub.shipment.entity.ShipmentStatus
import ru.itmo.warehousehub.shipment.service.ShipmentService
import java.net.URI

@RestController
@RequestMapping("/api/shipments")
@Validated
class ShipmentController(private val shipmentService: ShipmentService) {

    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): Mono<ResponseEntity<PageResponse<ShipmentResponse>>> =
        shipmentService.getAll(page, size).map { result ->
            ResponseEntity.ok()
                .header("X-Total-Count", result.total.toString())
                .body(PageResponse(result.content, result.page, result.size, result.hasNext))
        }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): Mono<ResponseEntity<ShipmentResponse>> =
        shipmentService.getById(id).map { ResponseEntity.ok(it) }

    @PostMapping
    fun create(@Valid @RequestBody request: ShipmentRequest): Mono<ResponseEntity<ShipmentResponse>> =
        shipmentService.create(request).map {
            ResponseEntity.created(URI.create("/api/shipments/${it.id}")).body(it)
        }

    @PutMapping("/{id}/courier")
    fun updateCourier(
        @PathVariable id: Long,
        @RequestParam(required = false) courierId: Long?
    ): Mono<ResponseEntity<ShipmentResponse>> =
        shipmentService.updateCourier(id, courierId).map { ResponseEntity.ok(it) }

    @PutMapping("/{id}/status")
    fun updateStatus(
        @PathVariable id: Long,
        @RequestParam status: ShipmentStatus
    ): Mono<ResponseEntity<ShipmentResponse>> =
        shipmentService.updateStatus(id, status).map { ResponseEntity.ok(it) }

    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): Mono<ResponseEntity<Void>> =
        shipmentService.delete(id).thenReturn(ResponseEntity.noContent().build())
}
