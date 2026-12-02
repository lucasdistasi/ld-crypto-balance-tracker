package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_HEADER
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransferRequest
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.validation.IdempotencyKey
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity

@Tag(name = "Crypto Transfer Controller", description = "Endpoints for transferring crypto holdings")
interface CryptoTransferControllerAPI {

    @Operation(summary = "Transfer a crypto holding between platforms")
    @ApiResponse(responseCode = "204", description = "Transfer applied successfully")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request, same source and target platform, or insufficient balance",
        content = [Content(mediaType = "application/problem+json", schema = Schema(implementation = ErrorResponse::class))],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Source holding, target platform, or fee asset not found",
        content = [Content(mediaType = "application/problem+json", schema = Schema(implementation = ErrorResponse::class))],
    )
    @ApiResponse(
        responseCode = "409",
        description = "Idempotency key was reused with a different transfer",
        content = [Content(mediaType = "application/problem+json", schema = Schema(implementation = ErrorResponse::class))],
    )
    fun transfer(
        @Parameter(
            name = IDEMPOTENCY_KEY_HEADER,
            `in` = ParameterIn.HEADER,
            required = true,
            description = "Unique key reused when retrying the same transfer",
            example = "82d5d8fc-f7a3-4f50-9c7c-24d0a2f550d3",
        )
        @IdempotencyKey idempotencyKey: String,
        @Valid request: CryptoTransferRequest,
    ): ResponseEntity<Void>
}
