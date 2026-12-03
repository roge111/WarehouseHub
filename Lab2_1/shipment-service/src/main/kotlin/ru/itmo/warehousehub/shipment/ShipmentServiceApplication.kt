package ru.itmo.warehousehub.shipment

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.cloud.openfeign.EnableFeignClients

@EnableFeignClients
@SpringBootApplication
class ShipmentServiceApplication

fun main(args: Array<String>) {
    runApplication<ShipmentServiceApplication>(*args)
}
