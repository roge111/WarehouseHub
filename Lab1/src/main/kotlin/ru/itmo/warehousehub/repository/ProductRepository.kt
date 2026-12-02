package ru.itmo.warehousehub.repository

import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import ru.itmo.warehousehub.entity.Product

interface ProductRepository : JpaRepository<Product, Long> {
    fun findAllByOrderByIdAsc(pageable: Pageable): List<Product>
    fun findByIdGreaterThanOrderByIdAsc(afterId: Long, pageable: Pageable): List<Product>
}
