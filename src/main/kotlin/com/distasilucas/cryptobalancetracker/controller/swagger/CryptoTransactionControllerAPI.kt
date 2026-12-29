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
import io.swagger.v3.oas.annotations.parameters.RequestBody as ApiRequestBody
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity

@Tag(name = "Crypto holdings", description = "Holdings, transactions, transfers, and asset catalog")
interface CryptoTransactionControllerAPI {

    @Operation(
        operationId = "recordCryptoTransaction",
        summary = "Record a CEX transaction",
        description = "The idempotency key may be reused when retrying the same transaction. The transaction and corresponding holding changes are applied atomically.",
    )
    @ApiResponse(responseCode = "201", description = "CEX transaction recorded successfully")
    @ApiResponse(
        responseCode = "400",
        description = "Missing/invalid idempotency key, invalid request, invalid crypto type, or insufficient holdings",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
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
                ExampleObject(
                    name = "Invalid request body",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Validation failed for request body",
                          "errors": ["Base quantity must be greater than zero"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Crypto type mismatch",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Crypto with id 'bitcoin' is a stablecoin",
                          "errors": ["Crypto with id 'bitcoin' is a stablecoin"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Insufficient holdings",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Insufficient balance for crypto 'tether' on platform 'BINANCE'",
                          "errors": ["Insufficient balance for crypto 'tether' on platform 'BINANCE'"]
                        }
                    """
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "CEX platform or crypto not found",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Platform not found",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Not Found",
                          "status": 404,
                          "detail": "Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 not found",
                          "errors": ["Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 not found"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Crypto not found",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Not Found",
                          "status": 404,
                          "detail": "Crypto with coingeckoId 'bitcoin' and coinMarketCapId '1' not found",
                          "errors": ["Crypto with coingeckoId 'bitcoin' and coinMarketCapId '1' not found"]
                        }
                    """
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "409",
        description = "Idempotency key is already being processed or was reused with a different transaction",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Idempotency key reused for a different transaction",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "Idempotency-Key was already used for a different transaction",
                          "errors": ["Idempotency-Key was already used for a different transaction"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Idempotency key is being processed",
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
        description = "Unknown error",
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
        )],
    )
    fun makeCEXTransaction(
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
                schema = Schema(implementation = CryptoTransactionRequest::class),
                examples = [ExampleObject(
                    name = "buy",
                    value = """
                        {
                          "platformId": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                          "side": "BUY",
                          "occurredAt": "2026-11-27T15:30:00",
                          "baseAsset": {
                            "coingeckoId": "bitcoin",
                            "coinMarketCapId": 1
                          },
                          "quoteAsset": {
                            "coingeckoId": "tether",
                            "coinMarketCapId": 825
                          },
                          "baseQuantity": 0.0158,
                          "quoteAmount": 25.89,
                          "unitPrice": 1639,
                          "fee": {
                            "amount": 0.0000158,
                            "asset": {
                              "coingeckoId": "bitcoin",
                              "coinMarketCapId": 1
                            },
                            "deductedFromReceivedAmount": true
                          }
                        }
                    """
                )],
            )],
        )
        @Valid request: CryptoTransactionRequest,
    ): ResponseEntity<Void>
}
