package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity

@Tag(name = "Crypto Price Target Controller", description = "Endpoints for managing crypto price targets")
interface CryptoPriceTargetControllerAPI {

    @Operation(summary = "Create a crypto price target")
    @ApiResponse(
        responseCode = "201",
        description = "Crypto price target created successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoPriceTargetResponse::class),
            examples = [
                ExampleObject(
                    value = """
                        {
                          "id": "8c2c82e3-1d07-4d6c-bd78-071e265c5c3c",
                          "crypto": {
                            "coinGeckoId": "bitcoin",
                            "coinMarketCapId": 1,
                            "name": "Bitcoin",
                            "symbol": "BTC",
                            "image": "https://example.com/bitcoin.png",
                            "price": {
                              "usd": "5"
                            }
                          },
                          "targetPrice": {
                            "usd": "10"
                          },
                          "changeToTarget": {
                            "usd": "5",
                            "percentage": 100.0
                          }
                        }
                    """,
                ),
                ExampleObject(
                    name = "Current price unavailable",
                    value = """
                        {
                          "id": "8c2c82e3-1d07-4d6c-bd78-071e265c5c3c",
                          "crypto": {
                            "coinGeckoId": "bitcoin",
                            "coinMarketCapId": 1,
                            "name": "Bitcoin",
                            "symbol": "BTC",
                            "image": "https://example.com/bitcoin.png",
                            "price": {
                              "usd": null
                            },
                            "valuationStatus": "UNAVAILABLE"
                          },
                          "targetPrice": {
                            "usd": "100000"
                          },
                          "changeToTarget": {
                            "usd": null,
                            "percentage": null
                          }
                        }
                    """,
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid crypto identifiers or target price",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Validation failed",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Validation failed for request body",
                      "errors": ["Target price must be greater than zero"]
                    }
                """
            )]
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Crypto was not found by the downstream crypto service",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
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
            )]
        )],
    )
    @ApiResponse(
        responseCode = "409",
        description = "The crypto already has five targets or this price target already exists",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Maximum price targets reached",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "Crypto with CoinGecko ID 'bitcoin' already has the maximum of 5 price targets",
                          "errors": ["Crypto with CoinGecko ID 'bitcoin' already has the maximum of 5 price targets"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Duplicate price target",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "A price target already exists for crypto 'bitcoin' at the requested price",
                          "errors": ["A price target already exists for crypto 'bitcoin' at the requested price"]
                        }
                    """
                )
            ]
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
    @ApiResponse(
        responseCode = "502",
        description = "Downstream crypto service unavailable",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Downstream service unavailable",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Gateway",
                      "status": 502,
                      "detail": "Downstream service is currently unavailable",
                      "errors": ["Downstream service is currently unavailable"]
                    }
                """
            )]
        )],
    )
    fun savePriceTarget(
        @Valid request: CreateCryptoPriceTargetRequest,
    ): ResponseEntity<CryptoPriceTargetResponse>
}
