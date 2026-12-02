package ru.itmo.warehousehub.entity

import jakarta.persistence.*
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import java.time.LocalDateTime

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

    @Column(name = "full_name", nullable = false)
    var fullName: String? = null

  

    @Column(name = "password_hash", nullable = false)
    var passwordHash: String? = null

    @Column(name = "created_at", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now()

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    var role: UserRole = UserRole.CUSTOMER

}
