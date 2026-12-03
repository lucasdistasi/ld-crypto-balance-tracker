package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity

@Tag(name = "Crypto Insights Controller", description = "Crypto portfolio insight endpoints")
interface CryptoInsightsControllerAPI {

    @Operation(
        summary = "Retrieve the top 10 cryptos by USD balance",
        description = "Aggregates each crypto's holdings across platforms and ranks them by current USD value.",
    )
    @ApiResponse(
        responseCode = "200",
        description = "Top cryptos returned successfully",
        content = [Content(
            mediaType = "application/json",
            array = ArraySchema(schema = Schema(implementation = TopCryptoBalanceResponse::class)),
            examples = [ExampleObject(
                value = """
                    [
                      {
                        "ticker": "BTC",
                        "balance": 1000.00
                      },
                      {
                        "ticker": "ETH",
                        "balance": 750.00
                      }
                    ]
                """,
            )],
        )],
    )
    @ApiResponse(responseCode = "204", description = "No positive crypto balances found")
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
                """,
            )],
        )],
    )
    @ApiResponse(
        responseCode = "502",
        description = "Downstream crypto service unavailable",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Gateway",
                      "status": 502,
                      "detail": "Downstream service is currently unavailable",
                      "errors": ["Downstream service is currently unavailable"]
                    }
                """,
            )],
        )],
    )
    fun retrieveTopCryptos(): ResponseEntity<List<TopCryptoBalanceResponse>>

    @Operation(
        summary = "Retrieve the current price and 24-hour change for owned cryptos",
        description = "Returns one entry per crypto with a positive holding, ordered by 24-hour percentage change descending, then symbol.",
    )
    @ApiResponse(
        responseCode = "200",
        description = "Crypto changes returned successfully",
        content = [Content(
            mediaType = "application/json",
            array = ArraySchema(schema = Schema(implementation = CryptoChangeResponse::class)),
            examples = [ExampleObject(
                value = """
                    [
                      {
                        "symbol": "BTC",
                        "price": 67250.25,
                        "percentageChange": 2.45
                      },
                      {
                        "symbol": "ETH",
                        "price": 3520.10,
                        "percentageChange": -1.20
                      }
                    ]
                """,
            )],
        )],
    )
    @ApiResponse(responseCode = "204", description = "No crypto changes are available")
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
                """,
            )],
        )],
    )
    @ApiResponse(
        responseCode = "502",
        description = "Downstream crypto service unavailable",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Gateway",
                      "status": 502,
                      "detail": "Downstream service is currently unavailable",
                      "errors": ["Downstream service is currently unavailable"]
                    }
                """,
            )],
        )],
    )
    fun retrieveCryptoChanges(): ResponseEntity<List<CryptoChangeResponse>>

    @Operation(
        summary = "Retrieve crypto balance and platform allocation insights",
        description = """
            Returns the total quantity and USD balance for a crypto, with per-platform quantities,
            USD balances, and allocation percentages. Decimal values are returned as strings to
            preserve precision. Platform allocations are ordered from highest to lowest.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Crypto insights returned successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoInsightsResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "cryptoInfo": {
                        "coingeckoId": "ethereum",
                        "name": "Ethereum",
                        "symbol": "ETH",
                        "image": "https://example.com/ethereum.png",
                        "price": {
                          "usd": "3500.00"
                        }
                      },
                      "quantity": "2.5",
                      "balances": {
                        "usd": "8750.00"
                      },
                      "platforms": [
                        {
                          "platformId": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                          "platformName": "BINANCE",
                          "quantity": "1.75",
                          "balances": {
                            "usd": "6125.00"
                          },
                          "allocationPercentage": 70.0
                        },
                        {
                          "platformId": "7c6f5d4e-3b2a-1c0d-9e8f-7a6b5c4d3e2f",
                          "platformName": "COLD WALLET",
                          "quantity": "0.75",
                          "balances": {
                            "usd": "2625.00"
                          },
                          "allocationPercentage": 30.0
                        }
                      ]
                    }
                """,
            )],
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "No positive holdings or crypto metadata were found",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Not Found",
                      "status": 404,
                      "detail": "No positive holdings found for crypto with id 'ethereum'",
                      "errors": ["No positive holdings found for crypto with id 'ethereum'"]
                    }
                """,
            )],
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
                """,
            )],
        )],
    )
    @ApiResponse(
        responseCode = "502",
        description = "The crypto service returned an invalid USD price",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Gateway",
                      "status": 502,
                      "detail": "Invalid USD price received for crypto with id 'ethereum'",
                      "errors": ["Invalid USD price received for crypto with id 'ethereum'"]
                    }
                """,
            )],
        )],
    )
    fun retrieveCryptoInsights(coingeckoCryptoId: String): ResponseEntity<CryptoInsightsResponse>
}
