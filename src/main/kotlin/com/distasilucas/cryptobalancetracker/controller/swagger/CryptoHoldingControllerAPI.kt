package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoCatalogResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingDetailsResponse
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

    @Operation(summary = "Get a crypto holding by ID")
    @ApiResponse(
        responseCode = "200",
        description = "Crypto holding returned successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoHoldingDetailsResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "id": "223e4567-e89b-12d3-a456-426614174000",
                      "coinGeckoId": "bitcoin",
                      "coinMarketCapId": 1,
                      "cryptoName": "Bitcoin",
                      "cryptoTicker": "BTC",
                      "cryptoImage": "https://example.com/bitcoin.png",
                      "holding": "0.5",
                      "platformName": "BINANCE"
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid holding ID",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid holding ID",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Invalid value not-a-uuid for holdingId",
                      "errors": ["Invalid value not-a-uuid for holdingId"]
                    }
                """
            )]
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Holding does not exist",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Holding not found",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Not Found",
                      "status": 404,
                      "detail": "Holding with id 223e4567-e89b-12d3-a456-426614174000 not found",
                      "errors": ["Holding with id 223e4567-e89b-12d3-a456-426614174000 not found"]
                    }
                """
            )]
        )],
    )
    @ApiResponse(
        responseCode = "502",
        description = "Crypto metadata is unavailable from ld-crypto-service",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Crypto metadata unavailable",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Gateway",
                      "status": 502,
                      "detail": "Crypto metadata unavailable for holding ID 223e4567-e89b-12d3-a456-426614174000",
                      "errors": ["Crypto metadata unavailable for holding ID 223e4567-e89b-12d3-a456-426614174000"]
                    }
                """
            )]
        )],
    )
    fun getHoldingById(
        @Parameter(description = "Holding UUID", example = "223e4567-e89b-12d3-a456-426614174000", required = true)
        holdingId: UUID,
    ): ResponseEntity<CryptoHoldingDetailsResponse>

    @Operation(
        summary = "Get a catalog of distinct portfolio cryptos",
        description = """
            By default, returns one entry per crypto with a positive holding, including stablecoins. Cryptos are
            deduplicated across platforms by CoinGecko ID. When platformId is provided, only holdings on that platform
            are used. When includeTracked is true, cryptos referenced by goals and price targets are added to the
            global catalog, even if they have no positive holdings.
            The response contains identity and display metadata only; it does not include quantities or balances.
            Missing crypto metadata is represented with null name, ticker, and image fields rather than omitting
            the crypto. An empty catalog is returned as 200 with an empty cryptos array.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Crypto catalog returned successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoCatalogResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "cryptos": [
                        {
                          "coinGeckoId": "bitcoin",
                          "coinMarketCapId": 1,
                          "name": "Bitcoin",
                          "ticker": "BTC",
                          "image": "https://example.com/bitcoin.png"
                        }
                      ]
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid platform ID or includeTracked cannot be combined with platformId",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid platform ID",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Invalid value not-a-uuid for platformId",
                      "errors": ["Invalid value not-a-uuid for platformId"]
                    }
                """
            ), ExampleObject(
                name = "Tracked cryptos requested with platform filter",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "includeTracked cannot be used together with platformId",
                      "errors": ["includeTracked cannot be used together with platformId"]
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "The requested platform does not exist",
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
                      "errors": ["Platform with id 8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d not found"]
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "500",
        description = "Conflicting CoinMarketCap IDs are stored for the same CoinGecko crypto",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Conflicting CoinMarketCap IDs",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Internal Server Error",
                      "status": 500,
                      "detail": "Conflicting CoinMarketCap IDs for crypto with CoinGecko ID 'bitcoin'",
                      "errors": ["Conflicting CoinMarketCap IDs for crypto with CoinGecko ID 'bitcoin'"]
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "500",
        description = "Conflicting CoinMarketCap IDs are stored for the same CoinGecko crypto",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
        )],
    )
    @ApiResponse(
        responseCode = "502",
        description = "The downstream crypto service request failed",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Downstream crypto service rejected the request",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Gateway",
                          "status": 502,
                          "detail": "Downstream crypto service rejected the request",
                          "errors": ["Downstream crypto service rejected the request"]
                        }
                    """
                ),
                ExampleObject(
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
                ),
                ExampleObject(
                    name = "Downstream service unreachable",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Gateway",
                          "status": 502,
                          "detail": "Downstream service is unreachable",
                          "errors": ["Downstream service is unreachable"]
                        }
                    """
                ),
            ],
        )],
    )
    fun getCryptoCatalog(
        @Parameter(
            description = "Optional platform UUID used to restrict the catalog",
            example = "8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d",
            required = false,
        )
        @RequestParam(value = "platformId", required = false) platformId: UUID?,
        @Parameter(
            description = "Include cryptos referenced by goals or price targets; valid only without platformId",
            example = "true",
            required = false,
        )
        @RequestParam(value = "includeTracked", required = false, defaultValue = "false") includeTracked: Boolean,
    ): ResponseEntity<CryptoCatalogResponse>

    @Operation(
        summary = "Get stablecoins with positive holdings",
        description = """
            Returns one entry per stablecoin with a positive holding, deduplicated by CoinGecko ID.
            When platformId is provided, only holdings on that platform are used. Stablecoin status is
            determined by ld-crypto-service; cryptos whose metadata is unavailable are omitted because
            their stablecoin status cannot be confirmed. The response contains identity and display metadata
            only, without quantities or balances. An empty result is returned as 200 with an empty cryptos array.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Stablecoin catalog returned successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoCatalogResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "cryptos": [
                        {
                          "coinGeckoId": "tether",
                          "coinMarketCapId": 825,
                          "name": "Tether",
                          "ticker": "USDT",
                          "image": "https://example.com/tether.png"
                        }
                      ]
                    }
                """
            )],
        )],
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
                      "detail": "Invalid value not-a-uuid for platformId",
                      "errors": ["Invalid value not-a-uuid for platformId"]
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "The requested platform does not exist",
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
                      "errors": ["Platform with id 8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d not found"]
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "500",
        description = "Conflicting CoinMarketCap IDs are stored for the same CoinGecko crypto",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Conflicting CoinMarketCap IDs",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Internal Server Error",
                      "status": 500,
                      "detail": "Conflicting CoinMarketCap IDs for crypto with CoinGecko ID 'bitcoin'",
                      "errors": ["Conflicting CoinMarketCap IDs for crypto with CoinGecko ID 'bitcoin'"]
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "502",
        description = "The downstream crypto service request failed",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Downstream crypto service rejected the request",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Gateway",
                          "status": 502,
                          "detail": "Downstream crypto service rejected the request",
                          "errors": ["Downstream crypto service rejected the request"]
                        }
                    """
                ),
                ExampleObject(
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
                ),
                ExampleObject(
                    name = "Downstream service unreachable",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Gateway",
                          "status": 502,
                          "detail": "Downstream service is unreachable",
                          "errors": ["Downstream service is unreachable"]
                        }
                    """
                ),
            ],
        )],
    )
    fun getStablecoinCatalog(
        @Parameter(
            description = "Optional platform UUID used to restrict the stablecoin catalog",
            example = "8a7b6c5d-4e3f-2a1b-0c9d-8e7f6a5b4c3d",
            required = false,
        )
        @RequestParam(value = "platformId", required = false) platformId: UUID?,
    ): ResponseEntity<CryptoCatalogResponse>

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
                          "holding": "0.5"
                        }
                      ],
                      "stablecoinHoldings": [
                        {
                          "coinGeckoId": "tether",
                          "coinMarketCapId": 825,
                          "name": "Tether",
                          "ticker": "USDT",
                          "image": "https://example.com/tether.png",
                          "holding": "200"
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
                      "holding": "200",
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
                      "errors": ["Downstream service is currently unavailable"]
                    }
                """
            )]
        )]
    )
    fun upsertStablecoinHolding(@Valid request: StablecoinHoldingRequest): ResponseEntity<CryptoHoldingResponse>
}
