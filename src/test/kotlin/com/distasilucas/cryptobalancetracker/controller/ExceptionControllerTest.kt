package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.UNKNOWN_ERROR
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.web.server.ResponseStatusException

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