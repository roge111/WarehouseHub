package ru.itmo.warehousehub.order.exception

import feign.FeignException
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

class NotFoundException(message: String) : RuntimeException(message)
class BadRequestException(message: String) : RuntimeException(message)
class ServiceUnavailableException(message: String) : RuntimeException(message)

data class FieldError(val field: String, val message: String)

data class ErrorResponse(
    val timestamp: LocalDateTime,
    val status: Int,
    val error: String,
    val message: String?,
    val path: String,
    val fieldErrors: List<FieldError>? = null
)

@RestControllerAdvice
class GlobalExceptionHandler {

    private val log = LoggerFactory.getLogger(GlobalExceptionHandler::class.java)

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleValidation(ex: MethodArgumentNotValidException, request: HttpServletRequest): ResponseEntity<ErrorResponse> {
        val errors = ex.bindingResult.fieldErrors.map { FieldError(it.field, it.defaultMessage ?: "некорректное значение") }
        return build(HttpStatus.BAD_REQUEST, "Ошибка валидации", request, errors)
    }

    @ExceptionHandler(HandlerMethodValidationException::class)
    fun handleParamValidation(ex: HandlerMethodValidationException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(HttpStatus.BAD_REQUEST, "Некорректные параметры запроса", request)

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleUnreadable(ex: HttpMessageNotReadableException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(HttpStatus.BAD_REQUEST, "Некорректное тело запроса", request)

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleConflict(ex: DataIntegrityViolationException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(HttpStatus.CONFLICT, "Конфликт данных: такая запись уже существует", request)

    @ExceptionHandler(ServiceUnavailableException::class)
    fun handleUnavailable(ex: ServiceUnavailableException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(HttpStatus.SERVICE_UNAVAILABLE, "Сервис временно недоступен", request, message = ex.message)

    @ExceptionHandler(FeignException::class)
    fun handleFeign(ex: FeignException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(HttpStatus.BAD_GATEWAY, "Ошибка вызова смежного сервиса", request)

    @ExceptionHandler(NotFoundException::class)
    fun handleNotFound(ex: NotFoundException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(HttpStatus.NOT_FOUND, "Не найдено", request, message = ex.message)

    @ExceptionHandler(BadRequestException::class)
    fun handleBadRequest(ex: BadRequestException, request: HttpServletRequest): ResponseEntity<ErrorResponse> =
        build(HttpStatus.BAD_REQUEST, "Некорректный запрос", request, message = ex.message)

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
    ): ResponseEntity<ErrorResponse> = ResponseEntity.status(status).body(
        ErrorResponse(LocalDateTime.now(), status.value(), error, message, request.requestURI, fieldErrors)
    )
}
