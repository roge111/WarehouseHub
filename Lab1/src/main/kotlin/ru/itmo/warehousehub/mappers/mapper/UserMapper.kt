package ru.itmo.warehousehub.mapper

import ru.itmo.warehousehub.dto.UserRequest
import ru.itmo.warehousehub.dto.UserResponse
import ru.itmo.warehousehub.entity.User
import ru.itmo.warehousehub.entity.UserRole




fun User.toResponse() = UserResponse(
    id = id,
    email = email,
    fullName = fullName,
    role = role,
    createdAt = createdAt
)

fun UserRequest.toEntity(): User {
    val user = User()
    user.email = email
    user.fullName = fullName
    user.role = role ?: UserRole.CUSTOMER
    user.passwordHash = passwordHash
    return user
}

