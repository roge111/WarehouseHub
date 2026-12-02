package ru.itmo.warehousehub.exception

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import jakarta.servlet.http.HttpServletRequest
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException
import java.time.LocalDateTime

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    // Валидация @Valid на теле запроса — 400
    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        val errors = ex.bindingResult.fieldErrors.map { FieldError(it.field, it.defaultMessage ?: "некорректное значение") }
        return build(HttpStatus.BAD_REQUEST, "Ошибка валидации", request, errors)
    }

    // Валидация параметров запроса (?size=100 и т.п.) — 400
    @ExceptionHandler(HandlerMethodValidationException::class)
    fun handleParamValidation(ex: HandlerMethodValidationException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        return build(HttpStatus.BAD_REQUEST, "Некорректные параметры запроса", request)
    }

    // Тело запроса не читается как JSON или не совпадает с типами полей — 400
    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadable(ex: HttpMessageNotReadableException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        return build(HttpStatus.BAD_REQUEST, "Некорректное тело запроса", request)
    }

    // Нарушение ограничений БД (уникальный email, sku и т.п.) — 409
    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleConflict(ex: DataIntegrityViolationException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        return build(HttpStatus.CONFLICT, "Конфликт данных: такая запись уже существует", request)
    }

    @ExceptionHandler(NotFoundException::class)
    fun handleNotFound(ex: NotFoundException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        return build(HttpStatus.NOT_FOUND, "Не найдено", request, message = ex.message)
    }

    @ExceptionHandler(BadRequestException::class)
    fun handleBadRequest(ex: BadRequestException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        return build(HttpStatus.BAD_REQUEST, "Некорректный запрос", request, message = ex.message)
    }

    // Всё непредвиденное — 500, без стектрейса наружу, но с полным стеком в лог
    @ExceptionHandler(Exception::class)
    fun handleInternal(ex: Exception, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        log.error("Необработанное исключение на {} {}", request.method, request.requestURI, ex)
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера", request)
    }

    private fun build(
        status: HttpStatus,
        error: String,
        request: HttpServletRequest,
        fieldErrors: List<FieldError>? = null,
        message: String? = null
    ): ResponseEntity<ErrorResponse> {
        val body = ErrorResponse(
            timestamp = LocalDateTime.now(),
            status = status.value(),
            error = error,
            message = message,
            path = request.requestURI,
            fieldErrors = fieldErrors
        )
        return ResponseEntity.status(status).body(body)
    }


    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleTypeMismatch(e: MethodArgumentTypeMismatchException): ResponseEntity<Map<String, String>> =
        ResponseEntity.badRequest().body(mapOf("error" to "Некорректное значение параметра: ${e.name}"))

}
