package ru.nto.team

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

class ApiException(val status: HttpStatus, val error: String) : RuntimeException(error)

class ValidationException(val errors: Map<String, String>) : RuntimeException("Validation failed")

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(ApiException::class)
    fun api(e: ApiException): ResponseEntity<Any> =
        ResponseEntity.status(e.status).body(mapOf("error" to e.error))

    @ExceptionHandler(ValidationException::class)
    fun validation(e: ValidationException): ResponseEntity<Any> =
        ResponseEntity.badRequest().body(mapOf("errors" to e.errors))
}