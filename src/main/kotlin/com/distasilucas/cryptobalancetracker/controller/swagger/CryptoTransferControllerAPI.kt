package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_HEADER
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransferRequest
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.validation.IdempotencyKey
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.parameters.RequestBody as ApiRequestBody
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity

@Tag(name = "Crypto holdings", description = "Holdings, transactions, transfers, and asset catalog")
interface CryptoTransferControllerAPI {

    @Operation(
        operationId = "transferCryptoHolding",
        summary = "Transfer a crypto holding between platforms",
        description = "Transfers are atomic and idempotent. The fee, when present, is charged to the source platform. When the fee uses the transferred asset, sendFullQuantity controls whether the destination receives the full requested amount or the fee is deducted from it.",
    )
    @ApiResponse(responseCode = "204", description = "Transfer applied successfully")
    @ApiResponse(
        responseCode = "400",
        description = "Missing or invalid idempotency key, invalid request, same source and target platform, or insufficient balance",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Invalid request",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Validation failed for request body",
                          "errors": ["Quantity to transfer must be greater than zero"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Same source and target platform",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Source and target platforms must be different",
                          "errors": ["Source and target platforms must be different"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Insufficient balance",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Insufficient balance for crypto 'bitcoin' on platform 'Cold Wallet'",
                          "errors": ["Insufficient balance for crypto 'bitcoin' on platform 'Cold Wallet'"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Missing idempotency key",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Required request header 'Idempotency-Key' is missing",
                          "errors": ["Required request header 'Idempotency-Key' is missing"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Blank idempotency key",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Header Idempotency-Key cannot be null or blank",
                          "errors": ["Header Idempotency-Key cannot be null or blank"]
                        }
                    """
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Source holding, target platform, or fee asset not found",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Source holding not found",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Not Found",
                          "status": 404,
                          "detail": "Holding with id 323e4567-e89b-12d3-a456-426614174000 not found",
                          "errors": ["Holding with id 323e4567-e89b-12d3-a456-426614174000 not found"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Target platform not found",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Not Found",
                          "status": 404,
                          "detail": "Platform with id 223e4567-e89b-12d3-a456-426614174000 not found",
                          "errors": ["Platform with id 223e4567-e89b-12d3-a456-426614174000 not found"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Fee asset not found",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Not Found",
                          "status": 404,
                          "detail": "Crypto with coingeckoId 'ethereum' and coinMarketCapId '1027' not found",
                          "errors": ["Crypto with coingeckoId 'ethereum' and coinMarketCapId '1027' not found"]
                        }
                    """
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "409",
        description = "Idempotency key is already being processed or was reused with a different transfer",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Idempotency key reused",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "Idempotency-Key was already used for a different transfer",
                          "errors": ["Idempotency-Key was already used for a different transfer"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Transfer already being processed",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "Idempotency-Key is already being processed",
                          "errors": ["Idempotency-Key is already being processed"]
                        }
                    """
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unexpected server error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Unknown error",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Internal Server Error",
                      "status": 500,
                      "detail": "An unknown error occurred",
                      "errors": ["An unknown error occurred"]
                    }
                """
            )]
        )]
    )
    fun transfer(
        @Parameter(
            name = IDEMPOTENCY_KEY_HEADER,
            `in` = ParameterIn.HEADER,
            required = true,
            description = "Unique key reused when retrying the same operation. Maximum length: 255 characters.",
            example = "82d5d8fc-f7a3-4f50-9c7c-24d0a2f550d3",
            schema = Schema(type = "string", minLength = 1, maxLength = 255),
        )
        @IdempotencyKey idempotencyKey: String,
        @ApiRequestBody(
            required = true,
            content = [Content(
                mediaType = "application/json",
                schema = Schema(implementation = CryptoTransferRequest::class),
                examples = [ExampleObject(
                    name = "transferWithFee",
                    value = """
                        {
                          "holdingId": "8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d",
                          "targetPlatformId": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                          "quantityToTransfer": 1,
                          "sendFullQuantity": false,
                          "fee": {
                            "amount": 0.01,
                            "asset": {
                              "coingeckoId": "ethereum",
                              "coinMarketCapId": 1027
                            }
                          }
                        }
                    """
                )],
            )],
        )
        @Valid request: CryptoTransferRequest,
    ): ResponseEntity<Void>
}
