package com.nstechnologies.fleet.api

import com.nstechnologies.fleet.service.InvalidStatusTransitionException
import com.nstechnologies.fleet.service.NotFoundException
import com.nstechnologies.fleet.service.ResourceConflictException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import java.time.Instant

data class ApiErrorResponse(
    val timestamp: Instant = Instant.now(),
    val status: Int,
    val error: String,
    val message: String,
    val details: Map<String, String> = emptyMap()
)

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(NotFoundException::class)
    fun notFound(exception: NotFoundException): ResponseEntity<ApiErrorResponse> =
        error(HttpStatus.NOT_FOUND, exception.message ?: "Resource was not found")

    @ExceptionHandler(ResourceConflictException::class, InvalidStatusTransitionException::class)
    fun conflict(exception: RuntimeException): ResponseEntity<ApiErrorResponse> =
        error(HttpStatus.CONFLICT, exception.message ?: "Request conflicts with current state")

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun dataIntegrity(exception: DataIntegrityViolationException): ResponseEntity<ApiErrorResponse> =
        error(HttpStatus.CONFLICT, "This record conflicts with existing data. Check unique fields like login ID, truck registration, driver license, customer email, customer code, or shipment code.")

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun validation(exception: MethodArgumentNotValidException): ResponseEntity<ApiErrorResponse> {
        val details = exception.bindingResult.allErrors
            .filterIsInstance<FieldError>()
            .associate { it.field to (it.defaultMessage ?: "Invalid value") }
        return error(HttpStatus.BAD_REQUEST, "Request validation failed", details)
    }

    private fun error(
        status: HttpStatus,
        message: String,
        details: Map<String, String> = emptyMap()
    ): ResponseEntity<ApiErrorResponse> =
        ResponseEntity.status(status).body(
            ApiErrorResponse(
                status = status.value(),
                error = status.reasonPhrase,
                message = message,
                details = details
            )
        )
}
