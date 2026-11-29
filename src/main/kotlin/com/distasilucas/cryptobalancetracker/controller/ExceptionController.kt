package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.UNKNOWN_ERROR
import io.github.oshai.kotlinlogging.KotlinLogging
import jakarta.validation.ConstraintViolationException
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingRequestHeaderException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.UnsatisfiedServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClientException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.resource.NoResourceFoundException
import tools.jackson.core.exc.StreamReadException
import tools.jackson.databind.exc.InvalidFormatException
import tools.jackson.databind.exc.MismatchedInputException
import java.sql.SQLException
import java.time.DateTimeException
import java.time.format.DateTimeParseException

private const val ERRORS = "errors"
private const val POSTGRES_UNIQUE_VIOLATION_SQL_STATE = "23505"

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

        return problemResponse(problemDetail, statusCode)
    }

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun handleMethodArgumentNotValidException(exception: MethodArgumentNotValidException): ResponseEntity<ProblemDetail> {
        log.debug { "A MethodArgumentNotValidException occurred: $exception" }

        val messages = exception.allErrors
            .map { it.defaultMessage ?: UNKNOWN_ERROR }
            .sorted()
        val problemDetail =
            ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed for request body")
        problemDetail.setProperty(ERRORS, messages)

        return problemResponse(problemDetail, HttpStatus.BAD_REQUEST)
    }

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolationException(exception: ConstraintViolationException): ResponseEntity<ProblemDetail> {
        log.debug(exception) { "A ConstraintViolationException has occurred" }

        val errors = exception.constraintViolations
            .map { it.message ?: UNKNOWN_ERROR }
            .sorted()
        val detail = exception.constraintViolations.singleOrNull()?.message ?: "Invalid fields."
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail)
        problemDetail.setProperty(ERRORS, errors)

        return problemResponse(problemDetail, HttpStatus.BAD_REQUEST)
    }

    @ExceptionHandler(DataIntegrityViolationException::class)
    fun handleDataIntegrityViolationException(
        exception: DataIntegrityViolationException
    ): ResponseEntity<ProblemDetail> {
        val isUniqueViolation = generateSequence(exception as Throwable?) { it.cause }
            .filterIsInstance<SQLException>()
            .any { it.sqlState == POSTGRES_UNIQUE_VIOLATION_SQL_STATE }

        if (!isUniqueViolation) {
            return handleException(exception)
        }

        val message = "A record with the same identifying values already exists"
        log.info(exception) { "A database unique constraint violation occurred" }
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, HttpStatus.CONFLICT)
    }

    @ExceptionHandler(MissingServletRequestParameterException::class)
    fun handleMissingServletRequestParameterException(
        exception: MissingServletRequestParameterException
    ): ResponseEntity<ProblemDetail> {
        log.debug(exception) { "A MissingServletRequestParameterException has occurred" }

        val detail = exception.body.detail ?: exception.message
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail)
        problemDetail.setProperty(ERRORS, listOf(detail))

        return problemResponse(problemDetail, HttpStatus.BAD_REQUEST)
    }

    @ExceptionHandler(MissingRequestHeaderException::class)
    fun handleMissingRequestHeaderException(
        exception: MissingRequestHeaderException
    ): ResponseEntity<ProblemDetail> {
        log.debug(exception) { "A MissingRequestHeaderException occurred" }

        val message = "Required request header '${exception.headerName}' is missing"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, HttpStatus.BAD_REQUEST)
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException::class)
    fun handleMethodArgumentTypeMismatchException(
        exception: MethodArgumentTypeMismatchException
    ): ResponseEntity<ProblemDetail> {
        log.debug(exception) { "A MethodArgumentTypeMismatchException has occurred" }

        val availableValues = exception.requiredType?.enumConstants?.contentToString()
        val message = if (availableValues != null) {
            "Invalid value '${exception.value}' for parameter '${exception.name}'. Expected one of: $availableValues"
        } else {
            "Invalid value ${exception.value} for ${exception.name}"
        }
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, HttpStatus.BAD_REQUEST)
    }

    @ExceptionHandler(UnsatisfiedServletRequestParameterException::class)
    fun handleUnsatisfiedServletRequestParameterException(
        exception: UnsatisfiedServletRequestParameterException
    ): ResponseEntity<ProblemDetail> {
        log.debug(exception) { "An UnsatisfiedServletRequestParameterException has occurred" }

        val paramConditions = exception.paramConditions.joinToString(", ")
        val actualParams = exception.actualParams.keys.joinToString(", ")
        val message = "Invalid request parameters. Required: [$paramConditions]. Received: [$actualParams]"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, HttpStatus.BAD_REQUEST)
    }

    @ExceptionHandler(NoResourceFoundException::class)
    fun handleNoResourceFoundException(exception: NoResourceFoundException): ResponseEntity<ProblemDetail> {
        log.debug(exception) { "A NoResourceFoundException has occurred" }

        val message = "Resource not found"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, HttpStatus.NOT_FOUND)
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException::class)
    fun handleHttpRequestMethodNotSupportedException(
        exception: HttpRequestMethodNotSupportedException
    ): ResponseEntity<ProblemDetail> {
        log.debug(exception) { "An HttpRequestMethodNotSupportedException has occurred" }

        val message = "HTTP method not supported for this resource"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.METHOD_NOT_ALLOWED, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, exception.statusCode, exception.headers)
    }

    @ExceptionHandler(HttpMessageNotReadableException::class)
    fun handleHttpMessageNotReadableException(exception: HttpMessageNotReadableException): ResponseEntity<ProblemDetail> {
        log.debug(exception) { "A HttpMessageNotReadableException has occurred" }

        val statusCode = HttpStatus.BAD_REQUEST
        val message = when (val cause = exception.mostSpecificCause) {
            is InvalidFormatException -> {
                val field = cause.path.joinToString(".") { it.propertyName }
                val targetType = cause.targetType

                if (targetType != null && targetType.isEnum) {
                    val allowedValues = targetType.enumConstants.joinToString(", ")
                    "Value '${cause.value}' is not valid for field '$field'. Allowed values: $allowedValues"
                } else {
                    "Value '${cause.value}' is not valid for field '$field'"
                }
            }

            is DateTimeParseException -> "Invalid date format '${cause.parsedString}'. Expected format is 'yyyy-MM-dd'"
            is DateTimeException -> "Invalid date format. Expected format is 'yyyy-MM-dd'"
            is MismatchedInputException -> "JSON structure does not match expected type"
            is IllegalArgumentException -> cause.message ?: "Invalid request parameter"
            is StreamReadException -> "Malformed JSON syntax"
            else -> "Unable to parse request body"
        }
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, statusCode)
    }

    @ExceptionHandler(HttpClientErrorException::class)
    fun handleHttpClientErrorException(exception: HttpClientErrorException): ResponseEntity<ProblemDetail> {
        log.warn(exception) { "Downstream service returned a client error" }

        val message = "Downstream crypto service rejected the request"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, HttpStatus.BAD_GATEWAY)
    }

    @ExceptionHandler(RestClientException::class)
    fun handleRestClientException(exception: RestClientException): ResponseEntity<ProblemDetail> {
        log.error(exception) { "An error occurred while calling a downstream service" }

        val message = "Downstream service is currently unavailable"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, HttpStatus.BAD_GATEWAY)
    }

    @ExceptionHandler(HttpServerErrorException::class)
    fun handleHttpServerErrorException(exception: HttpServerErrorException): ResponseEntity<ProblemDetail> {
        log.error(exception) { "Downstream service returned a server error" }

        val message = "Downstream service is currently unavailable"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, HttpStatus.BAD_GATEWAY)
    }

    @ExceptionHandler(ResourceAccessException::class)
    fun handleResourceAccessException(exception: ResourceAccessException): ResponseEntity<ProblemDetail> {
        log.error(exception) { "Failed to connect to downstream service" }

        val message = "Downstream service is unreachable"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, message)
        problemDetail.setProperty(ERRORS, listOf(message))

        return problemResponse(problemDetail, HttpStatus.BAD_GATEWAY)
    }

    @ExceptionHandler(Exception::class)
    fun handleException(exception: Exception): ResponseEntity<ProblemDetail> {
        log.error(exception) { "An unhandled exception has occurred" }

        val statusCode = HttpStatus.INTERNAL_SERVER_ERROR
        val problemDetail = ProblemDetail.forStatusAndDetail(statusCode, UNKNOWN_ERROR)
        problemDetail.setProperty(ERRORS, listOf(UNKNOWN_ERROR))

        return problemResponse(problemDetail, statusCode)
    }

    private fun problemResponse(
        problemDetail: ProblemDetail,
        statusCode: HttpStatusCode,
        headers: HttpHeaders = HttpHeaders()
    ): ResponseEntity<ProblemDetail> {
        val responseHeaders = HttpHeaders().apply {
            addAll(headers)
            contentType = MediaType.APPLICATION_PROBLEM_JSON
        }

        return ResponseEntity(problemDetail, responseHeaders, statusCode)
    }
}
