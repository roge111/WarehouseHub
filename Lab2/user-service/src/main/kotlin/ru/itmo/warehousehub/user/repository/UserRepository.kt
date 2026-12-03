package ru.itmo.warehousehub.user.repository

import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import ru.itmo.warehousehub.user.entity.User

interface UserRepository : JpaRepository<User, Long> {
    fun findByEmail(email: String): User?
    fun findAllByOrderByIdAsc(pageable: Pageable): List<User>
    fun findByIdGreaterThanOrderByIdAsc(afterId: Long, pageable: Pageable): List<User>
}
