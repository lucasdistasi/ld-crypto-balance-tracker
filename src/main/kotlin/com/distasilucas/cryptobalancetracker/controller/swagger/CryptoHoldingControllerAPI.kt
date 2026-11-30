package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingResponse
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.TransactionHoldingsResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RequestParam
import java.util.UUID

@Tag(name = "Crypto Holding Controller", description = "Endpoints for managing crypto holdings")
interface CryptoHoldingControllerAPI {

    @Operation(summary = "Get sellable and stablecoin holdings for a platform")
    @ApiResponse(
        responseCode = "200",
        description = "Platform holdings returned successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = TransactionHoldingsResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "sellableHoldings": [
                        {
                          "coinGeckoId": "bitcoin",
                          "coinMarketCapId": 1,
                          "name": "Bitcoin",
                          "ticker": "BTC",
                          "image": "https://example.com/bitcoin.png",
                          "holding": 0.5
                        }
                      ],
                      "stablecoinHoldings": [
                        {
                          "coinGeckoId": "tether",
                          "coinMarketCapId": 825,
                          "name": "Tether",
                          "ticker": "USDT",
                          "image": "https://example.com/tether.png",
                          "holding": 200.0
                        }
                      ]
                    }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid platform ID",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Failed to convert 'platformId' to UUID",
                      "instance": "/v1/cryptos/transaction-holdings",
                      "errors": ["Failed to convert 'platformId' to UUID"]
                    }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "404",
        description = "Platform not found",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Not Found",
                      "status": 404,
                      "detail": "Platform with id 8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d not found",
                      "instance": "/v1/cryptos/transaction-holdings",
                      "errors": ["Platform with id 8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d not found"]
                    }
                """
            )]
        )]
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
                      "instance": "/v1/cryptos/transaction-holdings",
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
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Gateway",
                      "status": 502,
                      "detail": "Downstream service is currently unavailable",
                      "instance": "/v1/cryptos/transaction-holdings",
                      "errors": ["Downstream service is currently unavailable"]
                    }
                """
            )]
        )]
    )
    fun getTransactionHoldings(
        @Parameter(
            description = "Platform UUID",
            example = "8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d",
            required = true,
        )
        @RequestParam("platformId") platformId: UUID,
    ): ResponseEntity<TransactionHoldingsResponse>

    @Operation(summary = "Set stablecoin holding balance")
    @ApiResponse(
        responseCode = "200",
        description = "Stablecoin holding balance set successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoHoldingResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "id": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                      "coinGeckoId": "tether",
                      "coinMarketCapId": 825,
                      "holding": 200.0,
                      "platformId": "8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d"
                    }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request or crypto is not a stablecoin",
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
                      "instance": "/v1/cryptos/stablecoins",
                      "errors": ["Quantity must be greater than zero"]
                    }
                """
            ), ExampleObject(
                name = "Not a stablecoin",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Crypto with coingeckoId 'bitcoin' and coinMarketCapId '1' is not a stablecoin",
                      "instance": "/v1/cryptos/stablecoins",
                      "errors": ["Crypto with coingeckoId 'bitcoin' and coinMarketCapId '1' is not a stablecoin"]
                    }
                """
            ), ExampleObject(
                name = "Symbol mismatch",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'",
                      "instance": "/v1/cryptos/stablecoins",
                      "errors": ["Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'"]
                    }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "404",
        description = "Platform or crypto not found",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Platform not found",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Not Found",
                      "status": 404,
                      "detail": "Platform with id 8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d not found",
                      "instance": "/v1/cryptos/stablecoins",
                      "errors": ["Platform with id 8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d not found"]
                    }
                """
            ), ExampleObject(
                name = "Crypto not found",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Not Found",
                      "status": 404,
                      "detail": "Crypto with coingeckoId 'unknown' and coinMarketCapId '999' not found",
                      "instance": "/v1/cryptos/stablecoins",
                      "errors": ["Crypto with coingeckoId 'unknown' and coinMarketCapId '999' not found"]
                    }
                """
            )]
        )]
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
                      "instance": "/v1/cryptos/stablecoins",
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
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Gateway",
                      "status": 502,
                      "detail": "Downstream service is currently unavailable",
                      "instance": "/v1/cryptos/stablecoins",
                      "errors": ["Downstream service is currently unavailable"]
                    }
                """
            )]
        )]
    )
    fun upsertStablecoinHolding(@Valid request: StablecoinHoldingRequest): ResponseEntity<CryptoHoldingResponse>
}
