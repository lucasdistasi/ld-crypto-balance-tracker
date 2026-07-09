package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.UNKNOWN_ERROR
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.springframework.core.MethodParameter
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.validation.FieldError
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.server.ResponseStatusException
import java.io.IOException

class ExceptionControllerTest {

    private val exceptionController = ExceptionController()

    @Test
    fun `should handle ResponseStatusException and return NOT_FOUND problem detail`() {
        val exception = ResponseStatusException(HttpStatus.NOT_FOUND, "Not found")
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Not found")
        problemDetail.setProperty("errors", "Not found")

        val response = exceptionController.handleResponseStatusException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.NOT_FOUND))
    }

    @Test
    fun `should handle ResponseStatusException with Unknown error`() {
        val exception = ResponseStatusException(HttpStatus.NOT_FOUND, null)
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, UNKNOWN_ERROR)
        problemDetail.setProperty("errors", UNKNOWN_ERROR)

        val response = exceptionController.handleResponseStatusException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.NOT_FOUND))
    }

    @Test
    fun `should handle 5xx ResponseStatusException and return server error problem detail`() {
        val exception = ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Server error")
        val problemDetail = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Server error")
        problemDetail.setProperty("errors", "Server error")

        val response = exceptionController.handleResponseStatusException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.INTERNAL_SERVER_ERROR))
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
        problemDetail.setProperty("errors", UNKNOWN_ERROR)

        val response = exceptionController.handleException(exception)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity(problemDetail, HttpStatus.INTERNAL_SERVER_ERROR))
    }
}
