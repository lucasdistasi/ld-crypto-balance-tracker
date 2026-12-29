package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.AssetAllocationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptosResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity

@Tag(name = "Crypto insights", description = "Crypto portfolio analytics")
interface CryptoInsightsControllerAPI {

    @Operation(
        operationId = "getTopCryptos",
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
        description = "Downstream crypto service unavailable",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Service unavailable",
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
        operationId = "getAllCryptoInsights",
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
            Each crypto includes a historicalSummary in USD when transaction metrics are available; it is null when no
            transaction history or a valid current USD price is unavailable, or ld-transaction-service cannot be reached.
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
                          },
                          "historicalSummary": {
                            "averageBuySellPrice": {
                              "averageBuyPrice": "45000",
                              "averageSellPrice": "48000"
                            },
                            "historicalPnl": {
                              "realizedNet": "500",
                              "realizedPct": "10",
                              "unrealizedNet": "1000",
                              "unrealizedPct": "20"
                            }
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
                          },
                          "historicalSummary": {
                            "averageBuySellPrice": {
                              "averageBuyPrice": "90000",
                              "averageSellPrice": "0"
                            },
                            "historicalPnl": {
                              "realizedNet": "0",
                              "realizedPct": "0",
                              "unrealizedNet": "1000",
                              "unrealizedPct": "10"
                            }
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
                          "historicalSummary": null,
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
            examples = [ExampleObject(
                name = "Service unavailable",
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
        operationId = "getCryptoDistribution",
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
    fun retrieveCryptoDistribution(): ResponseEntity<CryptoDistributionResponse>

    @Operation(
        operationId = "getAssetAllocation",
        summary = "Retrieve portfolio allocation grouped by asset category",
        description = """
            Returns exactly three categories: bitcoin, stablecoins, and altcoins. Bitcoin is identified by its CoinGecko
            ID, stablecoins by ld-crypto-service metadata, and all other classified cryptos are grouped as altcoins.
            Category balances aggregate positive holdings across platforms. USD and BTC balances are serialized as
            normalized decimal strings; allocation percentages are shares of the valued total USD balance.
            Bitcoin's BTC balance equals its held quantity. Other BTC balances use the BTC prices supplied by
            ld-crypto-service.

            Categories with no holdings have zero balances and zero allocation. When a crypto's metadata is missing,
            it is not assigned to a category; when a required price is unavailable, known valuations are returned
            with response-level valuation metadata. These cases are logged at WARN.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Asset allocation returned successfully, including for empty or partially valued portfolios",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = AssetAllocationResponse::class),
            examples = [
                ExampleObject(
                    name = "Complete allocation",
                    value = """
                    {
                      "assets": [
                        {
                          "type": "bitcoin",
                          "balanceUsd": "17850",
                          "balanceBtc": "0.198333",
                          "allocationPercentage": 54.09
                        },
                        {
                          "type": "stablecoins",
                          "balanceUsd": "8420",
                          "balanceBtc": "0.093556",
                          "allocationPercentage": 25.52
                        },
                        {
                          "type": "altcoins",
                          "balanceUsd": "6730",
                          "balanceBtc": "0.074778",
                          "allocationPercentage": 20.39
                        }
                      ]
                    }
                    """,
                ),
                ExampleObject(
                    name = "Partial valuation",
                    value = """
                    {
                      "assets": [
                        {
                          "type": "bitcoin",
                          "balanceUsd": "17850",
                          "balanceBtc": "0.198333",
                          "allocationPercentage": 100
                        },
                        {
                          "type": "stablecoins",
                          "balanceUsd": "0",
                          "balanceBtc": "0",
                          "allocationPercentage": 0
                        },
                        {
                          "type": "altcoins",
                          "balanceUsd": null,
                          "balanceBtc": null,
                          "allocationPercentage": null
                        }
                      ],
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
        responseCode = "502",
        description = "The downstream crypto service request failed",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Service unavailable",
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
    fun retrieveAssetAllocation(): ResponseEntity<AssetAllocationResponse>

    @Operation(
        operationId = "getCryptoChanges",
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
        description = "Downstream crypto service unavailable",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Service unavailable",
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
        operationId = "getCryptoInsights",
        summary = "Retrieve crypto balance and platform allocation insights",
        description = """
            Returns the total quantity and USD/BTC balances for a crypto, with per-platform quantities,
            USD/BTC balances, holding IDs, and allocation percentages. Each platform row represents exactly one positive
            holding; use its holdingId as the source ID when creating a transfer. The platforms array contains every positive platform allocation
            for table use. topPlatformsLimit identifies how many leading platforms to show individually in a chart;
            append others when it is non-null. Others aggregates all remaining platforms and includes their count,
            total quantity, USD/BTC balances, and allocation percentage. It is null when there are 10 or fewer platforms.
            Decimal quantities and balances are returned as strings to preserve precision.
            If the crypto has missing metadata or an invalid price, the known quantity and platform quantities are
            still returned; uncomputable monetary fields are null. Bitcoin's BTC balance equals its quantity.
            The response includes optional partial-valuation metadata and logs a WARN when USD valuation is unavailable.
            When the crypto is valued in USD, those markers are omitted.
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
                        "usd": "8750",
                        "btc": "0.21875"
                      },
                      "topPlatformsLimit": 10,
                      "platforms": [
                        {
                          "platformId": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                          "holdingId": "22fe40f0-8266-4cf5-bc99-0c25bb08f82c",
                          "platformName": "BINANCE",
                          "quantity": "1.75",
                          "balances": {
                            "usd": "6125",
                            "btc": "0.153125"
                          },
                          "allocationPercentage": 70
                        },
                        {
                          "platformId": "7c6f5d4e-3b2a-1c0d-9e8f-7a6b5c4d3e2f",
                          "holdingId": "be8ec91e-8c0a-4cf0-8d16-017c7db60c5c",
                          "platformName": "COLD WALLET",
                          "quantity": "0.75",
                          "balances": {
                            "usd": "2625",
                            "btc": "0.065625"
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
                        "usd": null,
                        "btc": null
                      },
                      "valuation": {
                        "complete": false,
                        "unpricedCryptoCount": 1
                      },
                      "topPlatformsLimit": 10,
                      "platforms": [
                        {
                          "platformId": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                          "holdingId": "22fe40f0-8266-4cf5-bc99-0c25bb08f82c",
                          "platformName": "BINANCE",
                          "quantity": "5",
                          "balances": {
                            "usd": null,
                            "btc": null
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
                name = "No positive holdings",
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
            examples = [ExampleObject(
                name = "Service unavailable",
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
    fun retrieveCryptoInsights(
        @Parameter(
            description = "CoinGecko asset ID.",
            example = "bitcoin",
            required = true,
        )
        coingeckoCryptoId: String,
    ): ResponseEntity<CryptoInsightsResponse>
}
