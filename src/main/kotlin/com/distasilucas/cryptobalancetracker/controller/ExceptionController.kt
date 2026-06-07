package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.UNKNOWN_ERROR
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.server.ResponseStatusException

private const val ERRORS = "errors"

@RestControllerAdvice
class ExceptionController {

    private val log = KotlinLogging.logger("ExceptionController")

    @ExceptionHandler(ResponseStatusException::class)
    fun handleResponseStatusException(exception: ResponseStatusException): ResponseEntity<ProblemDetail> {
        log.warn(exception) { "A ResponseStatusException has occurred" }

        val statusCode = exception.statusCode
        val message = exception.reason ?: UNKNOWN_ERROR
        val problemDetail = ProblemDetail.forStatusAndDetail(statusCode, message)
        problemDetail.setProperty(ERRORS, message)

        return ResponseEntity(problemDetail, statusCode)
    }

    @ExceptionHandler(Exception::class)
    fun handleException(exception: Exception): ResponseEntity<ProblemDetail> {
        log.error(exception) { "An unhandled exception has occurred" }

        val statusCode = HttpStatus.INTERNAL_SERVER_ERROR
        val problemDetail = ProblemDetail.forStatusAndDetail(statusCode, UNKNOWN_ERROR)
        problemDetail.setProperty(ERRORS, UNKNOWN_ERROR)

        return ResponseEntity(problemDetail, statusCode)
    }
}