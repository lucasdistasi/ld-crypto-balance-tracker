package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity

@Tag(name = "Portfolio insights", description = "Portfolio overview")
interface PortfolioInsightsControllerAPI {

    @Operation(
        operationId = "getInsightsSummary",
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
}
