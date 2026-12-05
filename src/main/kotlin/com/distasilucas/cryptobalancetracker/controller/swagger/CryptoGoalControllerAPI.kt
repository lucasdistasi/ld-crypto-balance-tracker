package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalResponse
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity

@Tag(name = "Crypto Goal Controller", description = "Endpoints for creating crypto goals")
interface CryptoGoalControllerAPI {

    @Operation(summary = "Create a crypto goal")
    @ApiResponse(
        responseCode = "201",
        description = "Crypto goal created successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoGoalResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "id": "8c2c82e3-1d07-4d6c-bd78-071e265c5c3c",
                      "crypto": {
                        "coinGeckoId": "bitcoin",
                        "coinMarketCapId": 1,
                        "name": "Bitcoin",
                        "symbol": "BTC",
                        "image": "https://example.com/bitcoin.png"
                      },
                      "targetQuantity": "1",
                      "currentQuantity": "0.5",
                      "completionPercentage": 50.0,
                      "remainingQuantity": "0.5",
                      "remainingValue": {
                        "usd": "25000.00"
                      }
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request, including a non-positive CoinMarketCap ID or target quantity",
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
                      "errors": ["Target quantity must be greater than zero"]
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
        description = "A goal already exists for the CoinGecko or CoinMarketCap ID",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Goal already exists",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Conflict",
                      "status": 409,
                      "detail": "A goal already exists for one of the provided crypto identifiers",
                      "errors": ["A goal already exists for one of the provided crypto identifiers"]
                    }
                """
            )]
        )],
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
                      "errors": ["An unknown error occurred"]
                    }
                """
            )]
        )]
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
    fun saveGoal(@Valid request: CreateCryptoGoalRequest): ResponseEntity<CryptoGoalResponse>
}
