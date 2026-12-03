package ru.itmo.warehousehub.user.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import java.time.LocalDateTime

enum class UserRole { CUSTOMER, COURIER, ADMIN }

@Entity
@Table(name = "users")
class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null

    @field:NotBlank(message = "Email обязателен")
    @field:Email(message = "Некорректный email")
    @Column(nullable = false, unique = true)
    var email: String? = null

    @field:NotBlank(message = "Имя обязательно")
    @Column(name = "full_name", nullable = false)
    var fullName: String? = null

    @field:NotBlank(message = "Пароль обязателен")
    @Column(name = "password_hash", nullable = false)
    var passwordHash: String? = null

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    var role: UserRole = UserRole.CUSTOMER

    @Column(name = "created_at", nullable = false, updatable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()
}
