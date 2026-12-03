package ru.itmo.warehousehub.user.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import ru.itmo.warehousehub.user.entity.UserRole
import java.time.LocalDateTime

class UserRequest(
    @field:NotBlank(message = "Email не может быть пустым")
    @field:Email(message = "Некорректный формат email")
    var email: String? = null,

    @field:NotBlank(message = "Имя не может быть пустым")
    var fullName: String? = null,

    var role: UserRole? = null,

    @field:NotBlank(message = "Пароль не может быть пустым")
    var passwordHash: String? = null
)

class UserResponse(
    var id: Long?,
    var email: String?,
    var fullName: String?,
    var role: UserRole?,
    var createdAt: LocalDateTime?
)

class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val hasNext: Boolean
)
