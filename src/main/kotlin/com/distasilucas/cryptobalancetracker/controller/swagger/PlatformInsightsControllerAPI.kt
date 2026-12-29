package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformsBalanceInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import java.util.UUID

@Tag(name = "Platform insights", description = "Platform balances and allocation analytics")
interface PlatformInsightsControllerAPI {

    @Operation(
        operationId = "getPlatformDistribution",
        summary = "Retrieve the top-10 platform distribution with an Others aggregate",
        description = """
            Returns the total USD portfolio balance, up to 10 platforms with positive crypto holdings, and a
            server-calculated Others aggregate for any remaining platforms. Each platform entry includes its ID,
            name, type, USD balance, and allocation percentage. Platforms are ordered by USD balance descending,
            allocation percentage descending, then name and ID.

            topPlatformsLimit identifies how many platforms are returned individually. Others contains the combined
            USD balance and allocation percentage for platforms ranked after that limit, plus platformCount.
            It is null when there are 10 or fewer platforms. Platforms with no positive crypto holdings are omitted.
            Monetary balances are decimal strings; allocation percentages are rounded to two decimals.
            Holdings with unavailable metadata/prices are excluded from numeric platform totals and Others, logged at
            WARN, and counted in an optional response-level valuation object. If no platforms can be valued,
            balances.usd is null. A complete response omits valuation.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Platform distribution returned successfully, including empty and partially valued portfolios",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PlatformDistributionResponse::class),
            examples = [
                ExampleObject(
                    name = "More than ten platforms",
                    value = """
                    {
                      "balances": {
                        "usd": "100000"
                      },
                      "topPlatformsLimit": 10,
                      "platforms": [
                        {
                          "id": "00000000-0000-0000-0000-000000000001",
                          "name": "BINANCE",
                          "type": "CEX",
                          "balances": {
                            "usd": "40000"
                          },
                          "allocationPercentage": 40
                        },
                        {
                          "id": "00000000-0000-0000-0000-000000000002",
                          "name": "COINBASE",
                          "type": "CEX",
                          "balances": {
                            "usd": "25000"
                          },
                          "allocationPercentage": 25
                        },
                        {
                          "id": "00000000-0000-0000-0000-000000000003",
                          "name": "KRAKEN",
                          "type": "CEX",
                          "balances": {
                            "usd": "12000"
                          },
                          "allocationPercentage": 12
                        },
                        {
                          "id": "00000000-0000-0000-0000-000000000004",
                          "name": "GEMINI",
                          "type": "CEX",
                          "balances": {
                            "usd": "7000"
                          },
                          "allocationPercentage": 7
                        },
                        {
                          "id": "00000000-0000-0000-0000-000000000005",
                          "name": "KUCOIN",
                          "type": "CEX",
                          "balances": {
                            "usd": "5000"
                          },
                          "allocationPercentage": 5
                        },
                        {
                          "id": "00000000-0000-0000-0000-000000000006",
                          "name": "LEDGER",
                          "type": "COLD_WALLET",
                          "balances": {
                            "usd": "3000"
                          },
                          "allocationPercentage": 3
                        },
                        {
                          "id": "00000000-0000-0000-0000-000000000007",
                          "name": "EXODUS",
                          "type": "HOT_WALLET",
                          "balances": {
                            "usd": "2000"
                          },
                          "allocationPercentage": 2
                        },
                        {
                          "id": "00000000-0000-0000-0000-000000000008",
                          "name": "METAMASK",
                          "type": "HOT_WALLET",
                          "balances": {
                            "usd": "1000"
                          },
                          "allocationPercentage": 1
                        },
                        {
                          "id": "00000000-0000-0000-0000-000000000009",
                          "name": "TRUST WALLET",
                          "type": "HOT_WALLET",
                          "balances": {
                            "usd": "700"
                          },
                          "allocationPercentage": 0.7
                        },
                        {
                          "id": "00000000-0000-0000-0000-000000000010",
                          "name": "COLD WALLET",
                          "type": "COLD_WALLET",
                          "balances": {
                            "usd": "500"
                          },
                          "allocationPercentage": 0.5
                        }
                      ],
                      "others": {
                        "name": "Others",
                        "balances": {
                          "usd": "3800"
                        },
                        "allocationPercentage": 3.8,
                        "platformCount": 2
                      }
                    }
                    """,
                ),
                ExampleObject(
                    name = "Empty portfolio",
                    value = """
                    {
                      "balances": {
                        "usd": "0"
                      },
                      "topPlatformsLimit": 10,
                      "platforms": [],
                      "others": null
                    }
                    """,
                ),
                ExampleObject(
                    name = "Partial valuation (platforms with no priced holdings are excluded)",
                    value = """
                    {
                      "balances": {
                        "usd": "10000"
                      },
                      "valuation": {
                        "complete": false,
                        "unpricedCryptoCount": 1
                      },
                      "topPlatformsLimit": 10,
                      "platforms": [
                        {
                          "id": "00000000-0000-0000-0000-000000000001",
                          "name": "BINANCE",
                          "type": "CEX",
                          "balances": {
                            "usd": "10000"
                          },
                          "allocationPercentage": 100
                        }
                      ],
                      "others": null
                    }
                    """,
                ),
                ExampleObject(
                    name = "No platforms could be valued",
                    value = """
                    {
                      "balances": {
                        "usd": null
                      },
                      "valuation": {
                        "complete": false,
                        "unpricedCryptoCount": 1
                      },
                      "topPlatformsLimit": 10,
                      "platforms": [],
                      "others": null
                    }
                    """,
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
                  "errors": [
                    "An unknown error occurred"
                  ]
                }
                """,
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
                    name = "Downstream service unavailable",
                    value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Gateway",
                      "status": 502,
                      "detail": "Downstream service is currently unavailable",
                      "errors": [
                        "Downstream service is currently unavailable"
                      ]
                    }
                    """,
                ),
            ],
        )],
    )
    fun retrievePlatformsDistribution(): ResponseEntity<PlatformDistributionResponse>

    @Operation(
        operationId = "getPlatformsBalanceInsights",
        summary = "Retrieve balance insights for every platform",
        description = """
            Returns one table row for every configured platform, including platforms with no positive crypto holdings.
            Each row contains the platform ID, name, type, USD balance, and allocation percentage against the total
            portfolio USD balance. Rows are ordered by USD balance descending, allocation percentage descending,
            then platform name and ID.

            Platforms without positive holdings have a zero USD balance and zero allocation. If the portfolio total is
            zero, every allocation is zero. This endpoint does not aggregate platforms into Others; use
            GET /v1/insights/platforms/balances for the top-10-plus-Others radial-chart distribution.
            When metadata or a price is unavailable for individual cryptos, platform totals contain only valued
            holdings and the response includes valuation metadata. A platform with holdings but no valued holdings
            has null balance/allocation rather than a fabricated zero.
            GET /v1/platforms remains the metadata-only endpoint.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Platform balance insights returned successfully, including an empty platform list",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PlatformsBalanceInsightsResponse::class),
            examples = [
                ExampleObject(
                    name = "Platforms with balances and an empty platform",
                    value = """
                    {
                      "platforms": [
                        {
                          "id": "8b91be13-9e2f-4d33-91a6-284467c12df0",
                          "name": "BINANCE",
                          "type": "CEX",
                          "balances": {
                            "usd": "7000"
                          },
                          "allocationPercentage": 100
                        },
                        {
                          "id": "7c6f5d4e-3b2a-1c0d-9e8f-7a6b5c4d3e2f",
                          "name": "COLD WALLET",
                          "type": "COLD_WALLET",
                          "balances": {
                            "usd": "0"
                          },
                          "allocationPercentage": 0
                        }
                      ]
                    }
                    """,
                ),
                ExampleObject(
                    name = "No platforms",
                    value = """
                        {
                          "platforms": []
                        }
                    """,
                ),
                ExampleObject(
                    name = "Partial valuation",
                    value = """
                    {
                      "valuation": {
                        "complete": false,
                        "unpricedCryptoCount": 1
                      },
                      "platforms": [
                        {
                          "id": "8b91be13-9e2f-4d33-91a6-284467c12df0",
                          "name": "BINANCE",
                          "type": "CEX",
                          "balances": {
                            "usd": "7000"
                          },
                          "allocationPercentage": 100
                        },
                        {
                          "id": "7c6f5d4e-3b2a-1c0d-9e8f-7a6b5c4d3e2f",
                          "name": "COLD WALLET",
                          "type": "COLD_WALLET",
                          "balances": {
                            "usd": "0"
                          },
                          "allocationPercentage": 0
                        },
                        {
                          "id": "00000000-0000-0000-0000-000000000003",
                          "name": "UNPRICED WALLET",
                          "type": "HOT_WALLET",
                          "balances": {
                            "usd": null
                          },
                          "allocationPercentage": null
                        }
                      ]
                    }
                    """,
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
                  "errors": [
                    "An unknown error occurred"
                  ]
                }
                """,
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
                    name = "Downstream service unavailable",
                    value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Gateway",
                      "status": 502,
                      "detail": "Downstream service is currently unavailable",
                      "errors": ["Downstream service is currently unavailable"]
                    }
                    """,
                ),
            ],
        )],
    )
    fun retrievePlatformsBalanceInsights(): ResponseEntity<PlatformsBalanceInsightsResponse>

    @Operation(
        operationId = "getPlatformInsights",
        summary = "Retrieve platform balance and crypto allocation insights",
        description = """
            Returns the platform's total USD and BTC balances and every positive crypto holding, ordered by exact USD balance
            descending, allocation percentage descending, then crypto name and CoinGecko ID. The cryptos array contains every entry for table use.
            topCryptosLimit identifies how many leading cryptos to show individually in a chart; append others when
            it is non-null. Others aggregates all remaining cryptos and includes their count, USD balance, and
            allocation percentage. It is null when there are 10 or fewer cryptos.
            Decimal quantities and balances are returned as strings to preserve precision.
            The BTC total sums holdings with a positive BTC price and is rounded to 8 decimal places. If only some
            holdings have a positive BTC price, the BTC total is partial; it is null when none do and zero when the
            platform has no positive holdings. BTC valuation is independent of the USD valuation metadata.
            Cryptos with unavailable prices remain in the full cryptos list with null monetary values and
            valuationStatus UNAVAILABLE. They are excluded from the portfolio total, allocations, and Others
            aggregate. The response-level valuation object reports the number of unpriced crypto IDs.
            platformId must be a UUID; malformed path values result in a 400 response.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Platform insights returned successfully, including when empty or partially valued",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PlatformInsightsResponse::class),
            examples = [
                ExampleObject(
                    name = "With positive holdings",
                    value = """
                    {
                      "platformInfo": {
                        "id": "8b91be13-9e2f-4d33-91a6-284467c12df0",
                        "name": "BINANCE",
                        "type": "CEX"
                      },
                      "balances": {
                        "usd": "10000",
                        "btc": "0.25"
                      },
                      "topCryptosLimit": 10,
                      "cryptos": [
                        {
                          "holdingId": "22fe40f0-8266-4cf5-bc99-0c25bb08f82c",
                          "coingeckoId": "bitcoin",
                          "name": "Bitcoin",
                          "symbol": "BTC",
                          "image": "https://example.com/bitcoin.png",
                          "quantity": "0.1",
                          "balances": {
                            "usd": "7000"
                          },
                          "allocationPercentage": 70
                        },
                        {
                          "holdingId": "be8ec91e-8c0a-4cf0-8d16-017c7db60c5c",
                          "coingeckoId": "ethereum",
                          "name": "Ethereum",
                          "symbol": "ETH",
                          "image": null,
                          "quantity": "1.5",
                          "balances": {
                            "usd": "3000"
                          },
                          "allocationPercentage": 30
                        }
                      ],
                      "others": null
                    }
                """,
                ),
                ExampleObject(
                    name = "No positive holdings",
                    value = """
                        {
                          "platformInfo": {
                            "id": "8b91be13-9e2f-4d33-91a6-284467c12df0",
                            "name": "BINANCE",
                            "type": "CEX"
                          },
                          "balances": {
                            "usd": "0",
                            "btc": "0"
                          },
                          "topCryptosLimit": 10,
                          "cryptos": [],
                          "others": null
                        }
                    """,
                ),
                ExampleObject(
                    name = "Partial valuation",
                    value = """
                    {
                      "platformInfo": {
                        "id": "8b91be13-9e2f-4d33-91a6-284467c12df0",
                        "name": "BINANCE",
                        "type": "CEX"
                      },
                      "balances": {
                        "usd": "7000",
                        "btc": "0.175"
                      },
                      "valuation": {
                        "complete": false,
                        "unpricedCryptoCount": 1
                      },
                      "topCryptosLimit": 10,
                      "cryptos": [
                        {
                          "holdingId": "22fe40f0-8266-4cf5-bc99-0c25bb08f82c",
                          "coingeckoId": "bitcoin",
                          "name": "Bitcoin",
                          "symbol": "BTC",
                          "image": "https://example.com/bitcoin.png",
                          "quantity": "0.1",
                          "balances": {
                            "usd": "7000"
                          },
                          "allocationPercentage": 100
                        },
                        {
                          "holdingId": "be8ec91e-8c0a-4cf0-8d16-017c7db60c5c",
                          "coingeckoId": "unknown-coin",
                          "name": null,
                          "symbol": null,
                          "image": null,
                          "quantity": "5",
                          "balances": {
                            "usd": null
                          },
                          "allocationPercentage": null,
                          "valuationStatus": "UNAVAILABLE"
                        }
                      ],
                      "others": null
                    }
                    """,
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Platform was not found",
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
                      "detail": "Platform with id 8b91be13-9e2f-4d33-91a6-284467c12df0 not found",
                      "errors": ["Platform with id 8b91be13-9e2f-4d33-91a6-284467c12df0 not found"]
                    }
                """,
            )],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "The platformId path parameter is not a valid UUID",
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
                name = "Unknown error",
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
        description = "The downstream crypto service request failed",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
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
                    """,
                ),
            ],
        )],
    )
    fun retrievePlatformInsights(
        @Parameter(
            description = "Platform UUID.",
            example = "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
            required = true,
        )
        platformId: UUID,
    ): ResponseEntity<PlatformInsightsResponse>
}
