package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.UNKNOWN_ERROR
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClientException
import org.springframework.web.server.ResponseStatusException

private const val ERRORS = "errors"

@RestControllerAdvice
class ExceptionController {

    private val log = KotlinLogging.logger("ExceptionController")

    @ExceptionHandler(ResponseStatusException::class)
    fun handleResponseStatusException(exception: ResponseStatusException): ResponseEntity<ProblemDetail> {
        val statusCode = exception.statusCode

        if (statusCode.is5xxServerError) {
            log.error(exception) { "A ResponseStatusException has occurred" }
        } else {
            log.info(exception) { "A ResponseStatusException has occurred" }
        }

        val message = exception.reason ?: UNKNOWN_ERROR
        val problemDetail = ProblemDetail.forStatusAndDetail(statusCode, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return ResponseEntity(problemDetail, statusCode)
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleMethodArgumentNotValidException(exception: MethodArgumentNotValidException): ResponseEntity<ProblemDetail> {
        log.info { "A MethodArgumentNotValidException occurred: $exception" }

        val messages = exception.allErrors
            .map { it.defaultMessage ?: UNKNOWN_ERROR }
            .sorted()
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed for request body")
        problemDetail.setProperty(ERRORS, messages)

        return ResponseEntity(problemDetail, HttpStatus.BAD_REQUEST)
    }

    @ExceptionHandler(HttpClientErrorException::class)
    fun handleHttpClientErrorException(exception: HttpClientErrorException): ResponseEntity<ProblemDetail> {
        log.info(exception) { "Downstream service returned a client error" }

        val message = "Downstream crypto service rejected the request"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return ResponseEntity(problemDetail, HttpStatus.BAD_GATEWAY)
    }

    @ExceptionHandler(RestClientException::class)
    fun handleRestClientException(exception: RestClientException): ResponseEntity<ProblemDetail> {
        log.error(exception) { "An error occurred while calling a downstream service" }

        val message = "Downstream service is currently unavailable"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return ResponseEntity(problemDetail, HttpStatus.BAD_GATEWAY)
    }

    @ExceptionHandler(HttpServerErrorException::class)
    fun handleHttpServerErrorException(exception: HttpServerErrorException): ResponseEntity<ProblemDetail> {
        log.error(exception) { "Downstream service returned a server error" }

        val message = "Downstream service is currently unavailable"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return ResponseEntity(problemDetail, HttpStatus.BAD_GATEWAY)
    }

    @ExceptionHandler(ResourceAccessException::class)
    fun handleResourceAccessException(exception: ResourceAccessException): ResponseEntity<ProblemDetail> {
        log.error(exception) { "Failed to connect to downstream service" }

        val message = "Downstream service is unreachable"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return ResponseEntity(problemDetail, HttpStatus.BAD_GATEWAY)
    }

    @ExceptionHandler(Exception::class)
    fun handleException(exception: Exception): ResponseEntity<ProblemDetail> {
        log.error(exception) { "An unhandled exception has occurred" }

        val statusCode = HttpStatus.INTERNAL_SERVER_ERROR
        val problemDetail = ProblemDetail.forStatusAndDetail(statusCode, UNKNOWN_ERROR)
        problemDetail.setProperty(ERRORS, listOf(UNKNOWN_ERROR))

        return ResponseEntity(problemDetail, statusCode)
    }
}