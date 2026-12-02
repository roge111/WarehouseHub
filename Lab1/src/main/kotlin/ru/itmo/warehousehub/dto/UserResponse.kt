package ru.itmo.warehousehub.dto

import ru.itmo.warehousehub.entity.UserRole
import java.time.LocalDateTime

class UserResponse(
    var id: Long?,
    var email: String?,
    var fullName: String?,
    var role: UserRole?,
    var createdAt: LocalDateTime? // <-- Пароль НЕ отдаем!
)
