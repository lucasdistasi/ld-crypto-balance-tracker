package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.UNKNOWN_ERROR
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.core.MethodParameter
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.HttpServerErrorException
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClientException
import org.springframework.web.server.ResponseStatusException
import java.io.IOException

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
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.NOT_FOUND))
    }

    @Test
    fun `should handle 5xx ResponseStatusException and return server error problem detail`() {
        val exception = ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Server error")
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Server error")
        problemDetail.setProperty("errors", listOf("Server error"))

        val response = exceptionController.handleResponseStatusException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.INTERNAL_SERVER_ERROR))
    }

    @Test
    fun `should handle ResponseStatusException with null reason and fall back to UNKNOWN_ERROR`() {
        val exception = ResponseStatusException(HttpStatus.NOT_FOUND, null)
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, UNKNOWN_ERROR)
        problemDetail.setProperty("errors", listOf(UNKNOWN_ERROR))

        val response = exceptionController.handleResponseStatusException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.NOT_FOUND))
    }

    @Test
    fun `should handle MethodArgumentNotValidException with multiple errors`() {
        val methodParameter = mockk<MethodParameter>()
        val bindingResult = BeanPropertyBindingResult(null, "target")
        bindingResult.addError(FieldError("target", "name", "Name must not be blank"))
        bindingResult.addError(FieldError("target", "ticker", "Ticker is invalid"))
        val exception = MethodArgumentNotValidException(methodParameter, bindingResult)

        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Validation failed for request body"
        )
        problemDetail.setProperty("errors", listOf("Name must not be blank", "Ticker is invalid"))

        val response = exceptionController.handleMethodArgumentNotValidException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should handle MethodArgumentNotValidException with single error`() {
        val methodParameter = mockk<MethodParameter>()
        val bindingResult = BeanPropertyBindingResult(null, "target")
        bindingResult.addError(FieldError("target", "name", "Name must not be blank"))
        val exception = MethodArgumentNotValidException(methodParameter, bindingResult)

        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Validation failed for request body"
        )
        problemDetail.setProperty("errors", listOf("Name must not be blank"))

        val response = exceptionController.handleMethodArgumentNotValidException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.BAD_REQUEST))
    }

    @Test
    fun `should handle MethodArgumentNotValidException with null defaultMessage`() {
        val methodParameter = mockk<MethodParameter>()
        val bindingResult = BeanPropertyBindingResult(null, "target")
        bindingResult.addError(FieldError("target", "name", null, false, null, null, null))
        val exception = MethodArgumentNotValidException(methodParameter, bindingResult)

        val problemDetail = ProblemDetail.forStatusAndDetail(
            HttpStatus.BAD_REQUEST,
            "Validation failed for request body"
        )
        problemDetail.setProperty("errors", listOf(UNKNOWN_ERROR))

        val response = exceptionController.handleMethodArgumentNotValidException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.BAD_REQUEST))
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
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.BAD_GATEWAY))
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
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.BAD_GATEWAY))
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
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.BAD_GATEWAY))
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
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.BAD_GATEWAY))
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
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.BAD_GATEWAY))
    }

    @Test
    fun `should return INTERNAL_SERVER_ERROR for generic or unhandled Exception`() {
        val exception = RuntimeException("Unexpected failure")
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, UNKNOWN_ERROR)
        problemDetail.setProperty("errors", listOf(UNKNOWN_ERROR))

        val response = exceptionController.handleException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.INTERNAL_SERVER_ERROR))
    }
}
