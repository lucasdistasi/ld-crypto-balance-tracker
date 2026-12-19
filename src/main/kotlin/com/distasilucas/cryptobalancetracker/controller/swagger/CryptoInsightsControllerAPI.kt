package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformsBalanceInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptosResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import java.util.UUID

@Tag(name = "Crypto Insights Controller", description = "Crypto portfolio insight endpoints")
interface CryptoInsightsControllerAPI {

    @Operation(
        summary = "Retrieve the portfolio summary",
        description = """
            Returns the current USD total, stablecoin liquidity, 24-hour balance change, and the best and worst
            owned non-stablecoin performers. The total reuses today's persisted balance when available and calculates
            a fallback from current holdings when it is missing. Per-crypto pricing issues produce a partial summary
            with valuation metadata; an empty portfolio is represented with zero balances and null performers.
            BTC totals and 24-hour changes use the persisted daily BTC balances. If today's snapshot is absent,
            the current BTC total is calculated from available BTC prices; incomplete prices are logged and only
            known BTC values are included.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Summary returned, including for an empty or partially valued portfolio",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = InsightsSummaryResponse::class),
            examples = [
                ExampleObject(
                    name = "Portfolio summary",
                    value = """
                    {
                      "balances": {
                        "total": {
                          "usd": "320.1",
                          "btc": "0.12345678"
                        },
                        "liquidity": "84"
                      },
                      "change24h": {
                        "usd": {
                          "amount": "25",
                          "percentage": 8.47
                        },
                        "btc": {
                          "amount": "0.02345678",
                          "percentage": 23.46
                        }
                      },
                      "topPerformers24h": {
                        "best": {
                          "id": "solana",
                          "name": "Solana",
                          "symbol": "SOL",
                          "image": "https://example.com/sol.png",
                          "price": {
                            "usd": "142.5",
                            "btc": "0.0035625"
                          },
                          "change24h": {
                            "percentage": 5.65
                          }
                        },
                        "worst": {
                          "id": "ethereum",
                          "name": "Ethereum",
                          "symbol": "ETH",
                          "image": "https://example.com/eth.png",
                          "price": {
                            "usd": "3120.4",
                            "btc": "0.07801"
                          },
                          "change24h": {
                            "percentage": -1.42
                          }
                        }
                      }
                    }
                    """,
                ),
                ExampleObject(
                    name = "Empty portfolio",
                    value = """
                    {
                      "balances": {
                        "total": {
                          "usd": "0",
                          "btc": "0"
                        },
                        "liquidity": "0"
                      },
                      "change24h": {
                        "usd": null,
                        "btc": null
                      },
                      "topPerformers24h": {
                        "best": null,
                        "worst": null
                      }
                    }
                    """,
                ),
                ExampleObject(
                    name = "Partial valuation",
                    value = """
                    {
                      "balances": {
                        "total": {
                          "usd": "84",
                          "btc": null
                        },
                        "liquidity": "84"
                      },
                      "change24h": {
                        "usd": null,
                        "btc": null
                      },
                      "topPerformers24h": {
                        "best": null,
                        "worst": null
                      },
                      "valuation": {
                        "complete": false,
                        "unpricedCryptoCount": 1
                      }
                    }
                    """,
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "500",
        description = "An unexpected server error occurred",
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
        description = "A downstream crypto service request failed",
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
                """,
            )],
        )],
    )
    fun retrieveInsightsSummary(): ResponseEntity<InsightsSummaryResponse>

    @Operation(
        summary = "Retrieve up to 10 crypto ticker and USD balance entries",
        description = """
            Aggregates each crypto's holdings across platforms and ranks them by current USD value, returning at most
            10 entries. Each entry contains only a ticker and USD balance. This endpoint does not return crypto names,
            images, allocation percentages, the full crypto list, or an Others aggregate.
            Unpriced cryptos are excluded from the ranking and counted in an optional response-level valuation object.
            The object is omitted when all owned cryptos have valid prices. Empty portfolios return an empty cryptos array.

            Use GET /v1/insights/cryptos/balances for the top-10 portfolio distribution, including crypto metadata,
            allocation percentages, and a precomputed Others aggregate for chart use.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Top crypto response returned successfully, including for an empty or partially valued portfolio",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = TopCryptosResponse::class),
            examples = [
                ExampleObject(
                    name = "Complete valuation",
                    value = """
                    {
                      "cryptos": [
                        {
                          "ticker": "BTC",
                          "balance": "1000"
                        },
                        {
                          "ticker": "ETH",
                          "balance": "750"
                        }
                      ]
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
                      "cryptos": [
                        {
                          "ticker": "BTC",
                          "balance": "1000"
                        }
                      ]
                    }
                    """,
                ),
                ExampleObject(
                    name = "Empty portfolio",
                    value = """{"cryptos": []}""",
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
    fun retrieveTopCryptos(): ResponseEntity<TopCryptosResponse>

    @Operation(
        summary = "Retrieve insights for all owned cryptos",
        description = """
            Returns one entry per crypto with positive holdings, aggregated across all platforms. Stablecoins are included.
            No pagination or server-side sorting/filtering is applied; the frontend can sort and filter the complete list.
            Each allocation percentage is the crypto's share of the valued total portfolio USD balance.
            Missing crypto metadata or an invalid/non-positive USD price is logged and represented with null valuation
            fields and valuationStatus UNAVAILABLE. The request returns partial results instead of failing because of
            an individual crypto. valuation is present only for partial results; valuationStatus is present only on
            affected crypto rows. An absent marker means valuation is complete/available.
            Monetary values and quantities are decimal strings.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "All crypto insights returned, including an empty portfolio or partial valuation",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = AllCryptoInsightsResponse::class),
            examples = [
                ExampleObject(
                    name = "Complete valuation",
                    value = """
                    {
                      "balances": {
                        "usd": "10000"
                      },
                      "cryptos": [
                        {
                          "coingeckoId": "bitcoin",
                          "name": "Bitcoin",
                          "symbol": "BTC",
                          "image": "https://example.com/bitcoin.png",
                          "quantity": "0.2",
                          "price": {
                            "usd": "50000",
                            "btc": "1"
                          },
                          "balances": {
                            "usd": "10000"
                          },
                          "allocationPercentage": 100,
                          "priceChange": {
                            "changePercentageIn24h": 2.41,
                            "changePercentageIn7d": -1.2,
                            "changePercentageIn30d": 8.73
                          }
                        }
                      ]
                    }
                    """,
                ),
                ExampleObject(
                    name = "Partial valuation",
                    value = """
                    {
                      "balances": {
                        "usd": "10000"
                      },
                      "valuation": {
                        "complete": false,
                        "unpricedCryptoCount": 1
                      },
                      "cryptos": [
                        {
                          "coingeckoId": "bitcoin",
                          "name": "Bitcoin",
                          "symbol": "BTC",
                          "image": null,
                          "quantity": "0.1",
                          "price": {
                            "usd": "100000",
                            "btc": "1"
                          },
                          "balances": {
                            "usd": "10000"
                          },
                          "allocationPercentage": 100,
                          "priceChange": {
                            "changePercentageIn24h": 2.41,
                            "changePercentageIn7d": -1.2,
                            "changePercentageIn30d": 8.73
                          }
                        },
                        {
                          "coingeckoId": "unknown-coin",
                          "name": null,
                          "symbol": null,
                          "image": null,
                          "quantity": "5",
                          "price": {
                            "usd": null,
                            "btc": null
                          },
                          "balances": {
                            "usd": null
                          },
                          "allocationPercentage": null,
                          "priceChange": null,
                          "valuationStatus": "UNAVAILABLE"
                        }
                      ]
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
                      "cryptos": []
                    }
                    """,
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
    fun retrieveAllCryptoInsights(): ResponseEntity<AllCryptoInsightsResponse>

    @Operation(
        summary = "Retrieve the full crypto distribution with a top-10 chart aggregate",
        description = """
            Returns up to 10 positive portfolio cryptos ordered by USD balance descending, allocation percentage
            descending, then name and CoinGecko ID. It also returns the total portfolio balance and a server-calculated
            Others aggregate for cryptos ranked below the top 10.
            This is distinct from GET /v1/top-cryptos, which returns only up to 10 ticker/balance entries.

            topCryptosLimit identifies how many cryptos are represented individually; the frontend can render the
            returned cryptos and append others when present. This endpoint does not return the individual cryptos
            represented by Others.
            The backend computes portfolio and Others balances and allocation percentages using precise decimal arithmetic.
            Monetary values are returned as decimal strings; allocation percentages are rounded to two decimals.
            Cryptos with missing metadata or invalid prices are excluded from the chart rows and Others calculation,
            logged at WARN, and counted in an optional response-level valuation object. When no cryptos can be valued,
            balances.usd is null. A complete response omits valuation.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Crypto distribution returned successfully, including empty and partially valued portfolios",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoDistributionResponse::class),
            examples = [
                ExampleObject(
                    name = "More than ten cryptos",
                    value = """
                    {
                      "balances": {
                        "usd": "100000"
                      },
                      "topCryptosLimit": 10,
                      "cryptos": [
                        {
                          "coingeckoId": "bitcoin",
                          "name": "Bitcoin",
                          "symbol": "BTC",
                          "image": "https://example.com/bitcoin.png",
                          "balances": {
                            "usd": "40000"
                          },
                          "allocationPercentage": 40
                        },
                        {
                          "coingeckoId": "ethereum",
                          "name": "Ethereum",
                          "symbol": "ETH",
                          "image": "https://example.com/ethereum.png",
                          "balances": {
                            "usd": "25000"
                          },
                          "allocationPercentage": 25
                        },
                        {
                          "coingeckoId": "solana",
                          "name": "Solana",
                          "symbol": "SOL",
                          "image": null,
                          "balances": {
                            "usd": "12000"
                          },
                          "allocationPercentage": 12
                        },
                        {
                          "coingeckoId": "binancecoin",
                          "name": "BNB",
                          "symbol": "BNB",
                          "image": null,
                          "balances": {
                            "usd": "7000"
                          },
                          "allocationPercentage": 7
                        },
                        {
                          "coingeckoId": "ripple",
                          "name": "XRP",
                          "symbol": "XRP",
                          "image": null,
                          "balances": {
                            "usd": "5000"
                          },
                          "allocationPercentage": 5
                        },
                        {
                          "coingeckoId": "matic-network",
                          "name": "Polygon",
                          "symbol": "MATIC",
                          "image": null,
                          "balances": {
                            "usd": "3800"
                          },
                          "allocationPercentage": 3.8
                        },
                        {
                          "coingeckoId": "cardano",
                          "name": "Cardano",
                          "symbol": "ADA",
                          "image": null,
                          "balances": {
                            "usd": "3000"
                          },
                          "allocationPercentage": 3
                        },
                        {
                          "coingeckoId": "dogecoin",
                          "name": "Dogecoin",
                          "symbol": "DOGE",
                          "image": null,
                          "balances": {
                            "usd": "2000"
                          },
                          "allocationPercentage": 2
                        },
                        {
                          "coingeckoId": "avalanche-2",
                          "name": "Avalanche",
                          "symbol": "AVAX",
                          "image": null,
                          "balances": {
                            "usd": "1000"
                          },
                          "allocationPercentage": 1
                        },
                        {
                          "coingeckoId": "chainlink",
                          "name": "Chainlink",
                          "symbol": "LINK",
                          "image": null,
                          "balances": {
                            "usd": "700"
                          },
                          "allocationPercentage": 0.7
                        }
                      ],
                      "others": {
                        "name": "Others",
                        "balances": {
                          "usd": "500"
                        },
                        "allocationPercentage": 0.5,
                        "cryptoCount": 1
                      }
                    }
                    """,
                ),
                ExampleObject(
                    name = "Empty portfolio (no cryptos)",
                    value = """
                    {
                      "balances": {
                        "usd": "0"
                      },
                      "topCryptosLimit": 10,
                      "cryptos": [],
                      "others": null
                    }
                    """,
                ),
                ExampleObject(
                    name = "Partial valuation (unpriced cryptos excluded)",
                    value = """
                    {
                      "balances": {
                        "usd": "10000"
                      },
                      "valuation": {
                        "complete": false,
                        "unpricedCryptoCount": 1
                      },
                      "topCryptosLimit": 10,
                      "cryptos": [
                        {
                          "coingeckoId": "bitcoin",
                          "name": "Bitcoin",
                          "symbol": "BTC",
                          "image": "https://example.com/bitcoin.png",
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
                    name = "No cryptos could be valued",
                    value = """
                    {
                      "balances": {
                        "usd": null
                      },
                      "valuation": {
                        "complete": false,
                        "unpricedCryptoCount": 1
                      },
                      "topCryptosLimit": 10,
                      "cryptos": [],
                      "others": null
                    }
                    """,
                ),
            ],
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
    @ApiResponse(
        responseCode = "500",
        description = "Unexpected server error",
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
                  "errors": [
                    "An unknown error occurred"
                  ]
                }
                """,
            )],
        )],
    )
    fun retrieveCryptoDistribution(): ResponseEntity<CryptoDistributionResponse>

    @Operation(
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
        summary = "Retrieve the current price and 24-hour change for owned cryptos",
        description = """
            Returns one entry per crypto with a positive holding, ordered by available 24-hour percentage change
            descending, then symbol. Each entry includes its CoinGecko ID. An unavailable
            price or metadata is logged and represented with null fields and valuationStatus UNAVAILABLE. The
            response-level valuation object is present only when partial; an absent marker means all assets are valued.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Crypto changes returned successfully, including when empty or partially valued",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoChangesResponse::class),
            examples = [
                ExampleObject(
                    name = "Complete valuation",
                    value = """
                    {
                      "cryptos": [
                        {
                          "coingeckoId": "bitcoin",
                          "symbol": "BTC",
                          "price": "67250.25",
                          "percentageChange": 2.45
                        },
                        {
                          "coingeckoId": "ethereum",
                          "symbol": "ETH",
                          "price": "3520.1",
                          "percentageChange": -1.2
                        }
                      ]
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
                      "cryptos": [
                        {
                          "coingeckoId": "bitcoin",
                          "symbol": "BTC",
                          "price": "67250.25",
                          "percentageChange": 2.45
                        },
                        {
                          "coingeckoId": "unknown-coin",
                          "symbol": null,
                          "price": null,
                          "percentageChange": null,
                          "valuationStatus": "UNAVAILABLE"
                        }
                      ]
                    }
                    """,
                ),
                ExampleObject(
                    name = "No positive holdings",
                    value = """{"cryptos": []}""",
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
    fun retrieveCryptoChanges(): ResponseEntity<CryptoChangesResponse>

    @Operation(
        summary = "Retrieve crypto balance and platform allocation insights",
        description = """
            Returns the total quantity and USD balance for a crypto, with per-platform quantities,
            USD balances, and allocation percentages. The platforms array contains every positive platform allocation
            for table use. topPlatformsLimit identifies how many leading platforms to show individually in a chart;
            append others when it is non-null. Others aggregates all remaining platforms and includes their count,
            total quantity, USD balance, and allocation percentage. It is null when there are 10 or fewer platforms.
            Decimal quantities and balances are returned as strings to preserve precision.
            If the crypto has missing metadata or an invalid price, the known quantity and platform quantities are
            still returned; uncomputable monetary fields are null. The response includes optional partial-valuation
            metadata and logs a WARN. When the crypto is valued, those markers are omitted.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Crypto insights returned successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoInsightsResponse::class),
            examples = [
                ExampleObject(
                    name = "Complete valuation",
                    value = """
                    {
                      "cryptoInfo": {
                        "coingeckoId": "ethereum",
                        "name": "Ethereum",
                        "symbol": "ETH",
                        "image": "https://example.com/ethereum.png",
                        "price": {
                          "usd": "3500",
                          "btc": "0.0875"
                        }
                      },
                      "quantity": "2.5",
                      "balances": {
                        "usd": "8750"
                      },
                      "topPlatformsLimit": 10,
                      "platforms": [
                        {
                          "platformId": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                          "platformName": "BINANCE",
                          "quantity": "1.75",
                          "balances": {
                            "usd": "6125"
                          },
                          "allocationPercentage": 70
                        },
                        {
                          "platformId": "7c6f5d4e-3b2a-1c0d-9e8f-7a6b5c4d3e2f",
                          "platformName": "COLD WALLET",
                          "quantity": "0.75",
                          "balances": {
                            "usd": "2625"
                          },
                          "allocationPercentage": 30
                        }
                      ],
                      "others": null
                    }
                """,
                ),
                ExampleObject(
                    name = "Unavailable crypto valuation",
                    value = """
                    {
                      "cryptoInfo": {
                        "coingeckoId": "unknown-coin",
                        "name": null,
                        "symbol": null,
                        "image": null,
                        "price": {
                          "usd": null,
                          "btc": null
                        },
                        "valuationStatus": "UNAVAILABLE"
                      },
                      "quantity": "5",
                      "balances": {
                        "usd": null
                      },
                      "valuation": {
                        "complete": false,
                        "unpricedCryptoCount": 1
                      },
                      "topPlatformsLimit": 10,
                      "platforms": [
                        {
                          "platformId": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                          "platformName": "BINANCE",
                          "quantity": "5",
                          "balances": {
                            "usd": null
                          },
                          "allocationPercentage": null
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
        description = "No positive holdings were found for the requested crypto",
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
        description = "The downstream crypto service request failed",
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
    fun retrieveCryptoInsights(coingeckoCryptoId: String): ResponseEntity<CryptoInsightsResponse>

    @Operation(
        summary = "Retrieve platform balance and crypto allocation insights",
        description = """
            Returns the platform's total USD balance and every positive crypto holding, ordered by exact USD balance
            descending, allocation percentage descending, then crypto name and CoinGecko ID. The cryptos array contains every entry for table use.
            topCryptosLimit identifies how many leading cryptos to show individually in a chart; append others when
            it is non-null. Others aggregates all remaining cryptos and includes their count, USD balance, and
            allocation percentage. It is null when there are 10 or fewer cryptos.
            Decimal quantities and balances are returned as strings to preserve precision.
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
                        "usd": "10000"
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
                            "usd": "0"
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
                        "usd": "7000"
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
    fun retrievePlatformInsights(platformId: UUID): ResponseEntity<PlatformInsightsResponse>
}
