package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.UNKNOWN_ERROR
import com.distasilucas.cryptobalancetracker.model.PlatformType
import io.mockk.every
import io.mockk.mockk
import jakarta.validation.ConstraintViolation
import jakarta.validation.ConstraintViolationException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.core.MethodParameter
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.http.MediaType
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.mock.http.MockHttpInputMessage
import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.validation.FieldError
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.UnsatisfiedServletRequestParameterException
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClientException
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.resource.NoResourceFoundException
import tools.jackson.core.JsonParser
import tools.jackson.core.exc.StreamReadException
import tools.jackson.databind.exc.InvalidFormatException
import tools.jackson.databind.exc.MismatchedInputException
import java.io.IOException
import java.sql.SQLException
import java.time.DateTimeException
import java.time.format.DateTimeParseException
import java.util.*

class ExceptionControllerTest {

    private val exceptionController = ExceptionController()

    @Test
    fun `should handle ResponseStatusException and return NOT_FOUND problem detail`() {
        val exception = ResponseStatusException(HttpStatus.NOT_FOUND, "Not found")
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Not found")
        problemDetail.setProperty("errors", listOf("Not found"))

        val response = exceptionController.handleResponseStatusException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.NOT_FOUND))
    }

    @Test
    fun `should handle 5xx ResponseStatusException and return server error problem detail`() {
        val exception = ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Server error")
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Server error")
        problemDetail.setProperty("errors", listOf("Server error"))

        val response = exceptionController.handleResponseStatusException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.INTERNAL_SERVER_ERROR))
    }

    @Test
    fun `should handle ResponseStatusException with null reason and fall back to UNKNOWN_ERROR`() {
        val exception = ResponseStatusException(HttpStatus.NOT_FOUND, null)
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, UNKNOWN_ERROR)
        problemDetail.setProperty("errors", listOf(UNKNOWN_ERROR))

        val response = exceptionController.handleResponseStatusException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.NOT_FOUND))
    }

    @Test
    fun `should handle MethodArgumentNotValidException with multiple errors`() {
        val methodParameterMock = mockk<MethodParameter>()
        val bindingResult = BeanPropertyBindingResult(null, "target")
        bindingResult.addError(FieldError("target", "name", "Name must not be blank"))
        bindingResult.addError(FieldError("target", "ticker", "Ticker is invalid"))
        val exception = MethodArgumentNotValidException(methodParameterMock, bindingResult)
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Validation failed for request body"
        )
        problemDetail.setProperty("errors", listOf("Name must not be blank", "Ticker is invalid"))

        val response = exceptionController.handleMethodArgumentNotValidException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should handle MethodArgumentNotValidException with single error`() {
        val methodParameterMock = mockk<MethodParameter>()
        val bindingResult = BeanPropertyBindingResult(null, "target")
        bindingResult.addError(FieldError("target", "name", "Name must not be blank"))
        val exception = MethodArgumentNotValidException(methodParameterMock, bindingResult)
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Validation failed for request body"
        )
        problemDetail.setProperty("errors", listOf("Name must not be blank"))

        val response = exceptionController.handleMethodArgumentNotValidException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should handle MethodArgumentNotValidException with null defaultMessage`() {
        val methodParameterMock = mockk<MethodParameter>()
        val bindingResult = BeanPropertyBindingResult(null, "target")
        bindingResult.addError(FieldError("target", "name", null, false, null, null, null))
        val exception = MethodArgumentNotValidException(methodParameterMock, bindingResult)
        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Validation failed for request body"
        )
        problemDetail.setProperty("errors", listOf(UNKNOWN_ERROR))

        val response = exceptionController.handleMethodArgumentNotValidException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should handle ConstraintViolationException with sorted messages`() {
        val nameViolationMock = mockk<ConstraintViolation<Any>>()
        val tickerViolationMock = mockk<ConstraintViolation<Any>>()

        every { nameViolationMock.message } returns "Name must not be blank"
        every { tickerViolationMock.message } returns "Ticker is invalid"

        val exception = ConstraintViolationException("Invalid fields", setOf(tickerViolationMock, nameViolationMock))
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid fields.")
        problemDetail.setProperty("errors", listOf("Name must not be blank", "Ticker is invalid"))

        val response = exceptionController.handleConstraintViolationException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should use UNKNOWN_ERROR when a constraint violation message is null`() {
        val violationMock = mockk<ConstraintViolation<Any>>()

        every { violationMock.message } returns null

        val exception = ConstraintViolationException("Invalid fields", setOf(violationMock))
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid fields.")
        problemDetail.setProperty("errors", listOf(UNKNOWN_ERROR))

        val response = exceptionController.handleConstraintViolationException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should return CONFLICT for a database unique constraint violation`() {
        val exception = DataIntegrityViolationException(
            "Duplicate key",
            SQLException("duplicate key value violates unique constraint", "23505"),
        )
        val message = "A record with the same identifying values already exists"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, message)
        problemDetail.setProperty("errors", listOf(message))

        val response = exceptionController.handleDataIntegrityViolationException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.CONFLICT))
    }

    @Test
    fun `should keep non-unique database integrity violations as INTERNAL_SERVER_ERROR`() {
        val exception = DataIntegrityViolationException(
            "Check constraint violation",
            SQLException("check constraint violation", "23514"),
        )
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, UNKNOWN_ERROR)
        problemDetail.setProperty("errors", listOf(UNKNOWN_ERROR))

        val response = exceptionController.handleDataIntegrityViolationException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.INTERNAL_SERVER_ERROR))
    }

    @Test
    fun `should handle MissingServletRequestParameterException`() {
        val exception = MissingServletRequestParameterException("currency", "String")
        val detail = exception.body.detail ?: exception.message
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail)
        problemDetail.setProperty("errors", listOf(detail))

        val response = exceptionController.handleMissingServletRequestParameterException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should use exception message when MissingServletRequestParameterException has no body detail`() {
        val exception = object : MissingServletRequestParameterException("currency", "String") {
            override fun getBody(): ProblemDetail = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST).apply {
                detail = null
            }
        }
        val detail = exception.message
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail)
        problemDetail.setProperty("errors", listOf(detail))

        val response = exceptionController.handleMissingServletRequestParameterException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should handle MethodArgumentTypeMismatchException for enum parameter`() {
        val exceptionMock = mockk<MethodArgumentTypeMismatchException>()

        every { exceptionMock.requiredType } returns PlatformType::class.java
        every { exceptionMock.value } returns "INVALID"
        every { exceptionMock.name } returns "type"

        val message =
            "Invalid value 'INVALID' for parameter 'type'. Expected one of: [HOT_WALLET, COLD_WALLET, CEX, DEX]"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message)
        problemDetail.setProperty("errors", listOf(message))

        val response = exceptionController.handleMethodArgumentTypeMismatchException(exceptionMock)

        assertThat(exceptionMock.requiredType).isEqualTo(PlatformType::class.java)
        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should handle MethodArgumentTypeMismatchException for non-enum parameter`() {
        val exception = MethodArgumentTypeMismatchException(
            "not-a-uuid",
            UUID::class.java,
            "id",
            mockk<MethodParameter>(relaxed = true),
            IllegalArgumentException("Invalid UUID")
        )
        val message = "Invalid value not-a-uuid for id"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message)
        problemDetail.setProperty("errors", listOf(message))

        val response = exceptionController.handleMethodArgumentTypeMismatchException(exception)

        assertThat(exception.requiredType).isEqualTo(UUID::class.java)
        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should handle UnsatisfiedServletRequestParameterException`() {
        val exception = UnsatisfiedServletRequestParameterException(
            arrayOf("name=lucas", "type=CEX"),
            mapOf("name" to arrayOf("alice"), "type" to arrayOf("DEX"))
        )
        val message = "Invalid request parameters. Required: [name=lucas, type=CEX]. Received: [name, type]"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, message)
        problemDetail.setProperty("errors", listOf(message))

        val response = exceptionController.handleUnsatisfiedServletRequestParameterException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should handle NoResourceFoundException with NOT_FOUND`() {
        val exception = NoResourceFoundException(HttpMethod.GET, "missing-resource", "Missing resource")
        val message = "Resource not found"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, message)
        problemDetail.setProperty("errors", listOf(message))

        val response = exceptionController.handleNoResourceFoundException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.NOT_FOUND))
    }

    @Test
    fun `should handle HttpRequestMethodNotSupportedException with METHOD_NOT_ALLOWED`() {
        val exception = HttpRequestMethodNotSupportedException("PATCH", listOf("GET", "POST"))
        val message = "HTTP method not supported for this resource"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.METHOD_NOT_ALLOWED, message)
        problemDetail.setProperty("errors", listOf(message))

        val response = exceptionController.handleHttpRequestMethodNotSupportedException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.METHOD_NOT_ALLOWED, exception.headers))
    }

    @Test
    fun `should handle HttpMessageNotReadableException and return BAD_REQUEST`() {
        val exception = HttpMessageNotReadableException(
            "Could not read request body",
            MockHttpInputMessage(ByteArray(0))
        )
        val expectedMessage = "Unable to parse request body"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, expectedMessage)
        problemDetail.setProperty("errors", listOf(expectedMessage))

        val response = exceptionController.handleHttpMessageNotReadableException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should list enum values for an invalid enum value`() {
        val cause = InvalidFormatException(
            mockk<JsonParser>(relaxed = true),
            "Invalid enum value",
            "INVALID",
            PlatformType::class.java
        )
        cause.prependPath(PlatformType::class.java, "type")
        val exceptionMock = mockk<HttpMessageNotReadableException>()

        every { exceptionMock.mostSpecificCause } returns cause

        val expectedMessage =
            "Value 'INVALID' is not valid for field 'type'. Allowed values: HOT_WALLET, COLD_WALLET, CEX, DEX"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, expectedMessage)
        problemDetail.setProperty("errors", listOf(expectedMessage))

        val response = exceptionController.handleHttpMessageNotReadableException(exceptionMock)

        assertThat(exceptionMock.mostSpecificCause).isSameAs(cause)
        assertThat(cause.targetType).isEqualTo(PlatformType::class.java)
        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should include field for invalid non-enum format`() {
        val cause = InvalidFormatException(
            mockk<JsonParser>(relaxed = true),
            "Value not valid",
            "abc",
            Int::class.java
        )
        cause.prependPath(Int::class.java, "age")
        val exception = unreadableRequestException(cause)

        val response = exceptionController.handleHttpMessageNotReadableException(exception)

        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.detail).isEqualTo("Value 'abc' is not valid for field 'age'")
    }

    @Test
    fun `should describe DateTimeParseException`() {
        val invalidDate = "2025-21-12"
        val exception = unreadableRequestException(DateTimeParseException("Invalid date", invalidDate, 0))

        val response = exceptionController.handleHttpMessageNotReadableException(exception)

        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.detail)
            .isEqualTo("Invalid date format '$invalidDate'. Expected format is 'yyyy-MM-dd'")
    }

    @Test
    fun `should describe DateTimeException`() {
        val exception = unreadableRequestException(DateTimeException("Invalid date"))

        val response = exceptionController.handleHttpMessageNotReadableException(exception)

        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.detail).isEqualTo("Invalid date format. Expected format is 'yyyy-MM-dd'")
    }

    @Test
    fun `should describe mismatched JSON input`() {
        val cause = MismatchedInputException.from(
            mockk<JsonParser>(relaxed = true),
            String::class.java,
            "Expected object but got array"
        )
        val exception = unreadableRequestException(cause)

        val response = exceptionController.handleHttpMessageNotReadableException(exception)

        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.detail).isEqualTo("JSON structure does not match expected type")
    }

    @Test
    fun `should use IllegalArgumentException message`() {
        val exception = unreadableRequestException(IllegalArgumentException("Invalid request value"))

        val response = exceptionController.handleHttpMessageNotReadableException(exception)

        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.detail).isEqualTo("Invalid request value")
    }

    @Test
    fun `should use fallback for IllegalArgumentException with null message`() {
        val exception = unreadableRequestException(IllegalArgumentException(null, null))

        val response = exceptionController.handleHttpMessageNotReadableException(exception)

        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.detail).isEqualTo("Invalid request parameter")
    }

    @Test
    fun `should describe malformed JSON syntax`() {
        val cause = StreamReadException(mockk<JsonParser>(relaxed = true), "Unexpected character")
        val exception = unreadableRequestException(cause)

        val response = exceptionController.handleHttpMessageNotReadableException(exception)

        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.detail).isEqualTo("Malformed JSON syntax")
    }

    @Test
    fun `should use fallback for unknown request parsing cause`() {
        val exception = unreadableRequestException(IOException("Unexpected IO error"))

        val response = exceptionController.handleHttpMessageNotReadableException(exception)

        assertThat(response.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(response.body?.detail).isEqualTo("Unable to parse request body")
    }

    @Test
    fun `should handle HttpClientErrorException and return BAD_GATEWAY`() {
        val exception = HttpClientErrorException.create(
            HttpStatus.NOT_FOUND,
            "Not Found",
            HttpHeaders(),
            "downstream body".toByteArray(),
            null
        )
        val expectedMessage = "Downstream crypto service rejected the request"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, expectedMessage)
        problemDetail.setProperty("errors", listOf(expectedMessage))

        val response = exceptionController.handleHttpClientErrorException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_GATEWAY))
    }

    @Test
    fun `should handle RestClientException and return BAD_GATEWAY`() {
        val exception = RestClientException("Unexpected downstream error")
        val expectedMessage = "Downstream service is currently unavailable"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, expectedMessage)
        problemDetail.setProperty("errors", listOf(expectedMessage))

        val response = exceptionController.handleRestClientException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_GATEWAY))
    }

    @Test
    fun `should handle HttpServerErrorException and return BAD_GATEWAY`() {
        val exception = HttpServerErrorException.create(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Internal Server Error",
            HttpHeaders(),
            "boom".toByteArray(),
            null
        )
        val expectedMessage = "Downstream service is currently unavailable"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, expectedMessage)
        problemDetail.setProperty("errors", listOf(expectedMessage))

        val response = exceptionController.handleHttpServerErrorException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_GATEWAY))
    }

    @Test
    fun `should handle ResourceAccessException and return BAD_GATEWAY`() {
        val exception = ResourceAccessException("Connection refused")
        val expectedMessage = "Downstream service is unreachable"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, expectedMessage)
        problemDetail.setProperty("errors", listOf(expectedMessage))

        val response = exceptionController.handleResourceAccessException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_GATEWAY))
    }

    @Test
    fun `should handle ResourceAccessException with cause and return BAD_GATEWAY`() {
        val exception = ResourceAccessException("Timeout", IOException("underlying cause"))
        val expectedMessage = "Downstream service is unreachable"
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, expectedMessage)
        problemDetail.setProperty("errors", listOf(expectedMessage))

        val response = exceptionController.handleResourceAccessException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.BAD_GATEWAY))
    }

    @Test
    fun `should return INTERNAL_SERVER_ERROR for generic or unhandled Exception`() {
        val exception = RuntimeException("Unexpected failure")
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, UNKNOWN_ERROR)
        problemDetail.setProperty("errors", listOf(UNKNOWN_ERROR))

        val response = exceptionController.handleException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(expectedProblemResponse(problemDetail, HttpStatus.INTERNAL_SERVER_ERROR))
    }

    private fun unreadableRequestException(cause: Throwable) = HttpMessageNotReadableException(
        "Invalid request body",
        cause,
        MockHttpInputMessage(ByteArray(0))
    )

    private fun expectedProblemResponse(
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
