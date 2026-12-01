package ru.itmo.warehousehub.exception

import java.time.LocalDateTime

class ErrorResponse(
    val timestamp: LocalDateTime,
    val status: Int,
    val error: String,
    val message: String?,
    val path: String?,
    val fieldErrors: List<FieldError>? = null
)

class FieldError(
    val field: String,
    val message: String
)
