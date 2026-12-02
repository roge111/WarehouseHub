package ru.itmo.warehousehub.controller

import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.*
import ru.itmo.warehousehub.api.PageResponse
import ru.itmo.warehousehub.api.toPageResponse
import ru.itmo.warehousehub.dto.ShipmentRequest
import ru.itmo.warehousehub.dto.ShipmentResponse
import ru.itmo.warehousehub.service.ShipmentService
import java.net.URI
import ru.itmo.warehousehub.entity.ShipmentStatus


@RestController
@RequestMapping("/api/shipments")
@Validated
class ShipmentController(
    private val shipmentService: ShipmentService
) {
    @GetMapping
    fun getAll(
        @RequestParam(defaultValue = "0") @Min(0) page: Int,
        @RequestParam(defaultValue = "20") @Min(1) @Max(50) size: Int
    ): ResponseEntity<PageResponse<ShipmentResponse>> {
        val result = shipmentService.getAllShipments(PageRequest.of(page, size, Sort.by("id")))
        return ResponseEntity.ok()
            .header("X-Total-Count", result.totalElements.toString())
            .body(result.toPageResponse())
    }

    @GetMapping("/{id}")
    fun getById(@PathVariable id: Long): ResponseEntity<ShipmentResponse> =
        ResponseEntity.ok(shipmentService.getShipment(id))

    @PostMapping
    fun create(@Valid @RequestBody request: ShipmentRequest): ResponseEntity<ShipmentResponse> {
        val created = shipmentService.createShipment(request)
        val location = URI.create("/api/shipments/${created.id}")
        return ResponseEntity.created(location).body(created)
    }

    @PutMapping("/{id}/courier")
    fun updateCourier(
        @PathVariable id: Long,
        @RequestParam(required = false) courierId: Long?
    ): ResponseEntity<ShipmentResponse> =
        ResponseEntity.ok(shipmentService.updateCourier(id, courierId))

        @PutMapping("/{id}/status")
        fun updateStatus(
            @PathVariable id: Long,
            @RequestParam status: ShipmentStatus
        ): ResponseEntity<ShipmentResponse> =
            ResponseEntity.ok(shipmentService.updateStatus(id, status))


    @DeleteMapping("/{id}")
    fun delete(@PathVariable id: Long): ResponseEntity<Void> {
        shipmentService.deleteShipment(id)
        return ResponseEntity.noContent().build()
    }
}
