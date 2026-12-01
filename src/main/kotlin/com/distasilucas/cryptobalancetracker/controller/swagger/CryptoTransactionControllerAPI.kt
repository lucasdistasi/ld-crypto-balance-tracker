package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_HEADER
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransactionRequest
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.validation.IdempotencyKey
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity

@Tag(name = "Crypto Transaction Controller", description = "Endpoints for recording crypto transactions")
interface CryptoTransactionControllerAPI {

    @Operation(summary = "Record a CEX transaction")
    @ApiResponse(responseCode = "201", description = "CEX transaction recorded successfully")
    @ApiResponse(
        responseCode = "400",
        description = "Missing/invalid idempotency key, invalid request, invalid crypto type, or insufficient holdings",
        content = [Content(mediaType = "application/problem+json", schema = Schema(implementation = ErrorResponse::class))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "CEX platform or crypto not found",
        content = [Content(mediaType = "application/problem+json", schema = Schema(implementation = ErrorResponse::class))],
    )
    @ApiResponse(
        responseCode = "409",
        description = "Idempotency key was reused with a different transaction",
        content = [Content(mediaType = "application/problem+json", schema = Schema(implementation = ErrorResponse::class))],
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Internal Server Error",
                      "status": 500,
                      "detail": "An unknown error occurred",
                      "instance": "/v1/cryptos/transactions",
                      "errors": ["An unknown error occurred"]
                    }
                """
            )]
        )],
    )
    fun makeCEXTransaction(
        @Parameter(
            name = IDEMPOTENCY_KEY_HEADER,
            `in` = ParameterIn.HEADER,
            required = true,
            description = "Unique key reused when retrying the same transaction",
            example = "82d5d8fc-f7a3-4f50-9c7c-24d0a2f550d3",
        )
        @IdempotencyKey idempotencyKey: String,
        @Valid request: CryptoTransactionRequest,
    ): ResponseEntity<Void>
}
