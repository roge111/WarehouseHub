package ru.itmo.warehousehub.shipment.exception

import feign.FeignException
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.HandlerMethodValidationException
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.ServerWebInputException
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
    fun handleValidation(ex: MethodArgumentNotValidException, exchange: ServerWebExchange): ResponseEntity<ErrorResponse> {
        val errors = ex.bindingResult.fieldErrors.map { FieldError(it.field, it.defaultMessage ?: "некорректное значение") }
        return build(HttpStatus.BAD_REQUEST, "Ошибка валидации", exchange, errors)
    }

    @ExceptionHandler(HandlerMethodValidationException::class)
    fun handleParamValidation(ex: HandlerMethodValidationException, exchange: ServerWebExchange): ResponseEntity<ErrorResponse> =
        build(HttpStatus.BAD_REQUEST, "Некорректные параметры запроса", exchange)

    @ExceptionHandler(ServerWebInputException::class)
    fun handleUnreadable(ex: ServerWebInputException, exchange: ServerWebExchange): ResponseEntity<ErrorResponse> =
        build(HttpStatus.BAD_REQUEST, "Некорректное тело запроса", exchange)

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleConflict(ex: DataIntegrityViolationException, exchange: ServerWebExchange): ResponseEntity<ErrorResponse> =
        build(HttpStatus.CONFLICT, "Конфликт данных: такая запись уже существует", exchange)

    @ExceptionHandler(ServiceUnavailableException::class)
    fun handleUnavailable(ex: ServiceUnavailableException, exchange: ServerWebExchange): ResponseEntity<ErrorResponse> =
        build(HttpStatus.SERVICE_UNAVAILABLE, "Сервис временно недоступен", exchange, message = ex.message)

    @ExceptionHandler(FeignException.NotFound::class)
    fun handleFeignNotFound(ex: FeignException.NotFound, exchange: ServerWebExchange): ResponseEntity<ErrorResponse> =
        build(HttpStatus.NOT_FOUND, "Связанная сущность не найдена", exchange, message = ex.message)

    @ExceptionHandler(FeignException::class)
    fun handleFeign(ex: FeignException, exchange: ServerWebExchange): ResponseEntity<ErrorResponse> =
        build(HttpStatus.BAD_GATEWAY, "Ошибка вызова смежного сервиса", exchange)

    @ExceptionHandler(NotFoundException::class)
    fun handleNotFound(ex: NotFoundException, exchange: ServerWebExchange): ResponseEntity<ErrorResponse> =
        build(HttpStatus.NOT_FOUND, "Не найдено", exchange, message = ex.message)

    @ExceptionHandler(BadRequestException::class)
    fun handleBadRequest(ex: BadRequestException, exchange: ServerWebExchange): ResponseEntity<ErrorResponse> =
        build(HttpStatus.BAD_REQUEST, "Некорректный запрос", exchange, message = ex.message)

    @ExceptionHandler(Exception::class)
    fun handleInternal(ex: Exception, exchange: ServerWebExchange): ResponseEntity<ErrorResponse> {
        log.error("Необработанное исключение на {} {}", exchange.request.method, exchange.request.path, ex)
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера", exchange)
    }

    private fun build(
        status: HttpStatus,
        error: String,
        exchange: ServerWebExchange,
        fieldErrors: List<FieldError>? = null,
        message: String? = null
    ): ResponseEntity<ErrorResponse> = ResponseEntity.status(status).body(
        ErrorResponse(
            LocalDateTime.now(),
            status.value(),
            error,
            message,
            exchange.request.path.value(),
            fieldErrors
        )
    )
}
