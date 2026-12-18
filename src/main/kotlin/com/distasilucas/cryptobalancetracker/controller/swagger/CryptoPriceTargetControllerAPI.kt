package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.constants.PAGE_MIN
import com.distasilucas.cryptobalancetracker.constants.PAGE_MIN_MESSAGE
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MAX
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MAX_MESSAGE
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MIN
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MIN_MESSAGE
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.PageCryptoPriceTargetResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.ResponseEntity
import java.util.UUID

@Tag(name = "Crypto Price Target Controller", description = "Endpoints for managing crypto price targets")
interface CryptoPriceTargetControllerAPI {

    @Operation(summary = "Retrieve crypto price targets for a page")
    @ApiResponse(
        responseCode = "200",
        description = "Requested page of price targets with pagination metadata, ordered by CoinGecko ID and target price ascending",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PageCryptoPriceTargetResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "page": 0,
                      "totalPages": 1,
                      "totalElements": 1,
                      "currentPageSize": 1,
                      "hasNextPage": false,
                      "hasPreviousPage": false,
                      "content": [
                        {
                          "id": "8c2c82e3-1d07-4d6c-bd78-071e265c5c3c",
                          "crypto": {
                            "coinGeckoId": "bitcoin",
                            "coinMarketCapId": 1,
                            "name": "Bitcoin",
                            "symbol": "BTC",
                            "image": "https://example.com/bitcoin.png",
                            "price": {
                              "usd": "95000",
                              "btc": "1"
                            }
                          },
                          "targetPrice": {
                            "usd": "100000"
                          },
                          "changeToTarget": {
                            "usd": "5000",
                            "percentage": 5.26
                          }
                        }
                      ]
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "Page must be non-negative and page size must be between 5 and 100",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid page parameters",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Page must be greater than or equal to zero",
                      "errors": ["Page must be greater than or equal to zero"]
                    }
                """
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
                """
            )]
        )],
    )
    @ApiResponse(
        responseCode = "502",
        description = "Crypto data is unavailable or missing for at least one target on this page",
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
                      "detail": "Crypto metadata unavailable for price target crypto IDs: bitcoin",
                      "errors": ["Crypto metadata unavailable for price target crypto IDs: bitcoin"]
                    }
                """
            )]
        )],
    )
    fun getPriceTargets(
        @Parameter(description = "Zero-based page number; defaults to 0", example = "0")
        @Min(value = PAGE_MIN, message = PAGE_MIN_MESSAGE)
        page: Int,
        @Parameter(description = "Page size from 5 to 100; defaults to 10", example = "10")
        @Min(value = PAGE_SIZE_MIN, message = PAGE_SIZE_MIN_MESSAGE)
        @Max(value = PAGE_SIZE_MAX, message = PAGE_SIZE_MAX_MESSAGE)
        size: Int,
    ): ResponseEntity<PageCryptoPriceTargetResponse>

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
                              "usd": "5",
                              "btc": "1"
                            }
                          },
                          "targetPrice": {
                            "usd": "10"
                          },
                          "changeToTarget": {
                            "usd": "5",
                            "percentage": 100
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
                              "usd": null,
                              "btc": null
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

    @Operation(summary = "Retrieve a crypto price target by ID")
    @ApiResponse(
        responseCode = "200",
        description = "Crypto price target retrieved successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoPriceTargetResponse::class),
            examples = [ExampleObject(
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
                          "usd": "95000",
                          "btc": "1"
                        }
                      },
                      "targetPrice": {
                        "usd": "100000"
                      },
                      "changeToTarget": {
                        "usd": "5000",
                        "percentage": 5.26
                      }
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid price target ID",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid price target ID",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Invalid value invalid-id for priceTargetId",
                      "errors": ["Invalid value invalid-id for priceTargetId"]
                    }
                """
            )],
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Price target or associated crypto does not exist",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Price target not found",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Not Found",
                      "status": 404,
                      "detail": "Crypto price target with id 8c2c82e3-1d07-4d6c-bd78-071e265c5c3c not found",
                      "errors": ["Crypto price target with id 8c2c82e3-1d07-4d6c-bd78-071e265c5c3c not found"]
                    }
                """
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
    fun getPriceTargetById(
        @Parameter(description = "Price target UUID")
        priceTargetId: UUID,
    ): ResponseEntity<CryptoPriceTargetResponse>

    @Operation(summary = "Update a crypto price target's USD price")
    @ApiResponse(
        responseCode = "200",
        description = "Crypto price target updated successfully",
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
                              "usd": "95000",
                              "btc": "1"
                            }
                          },
                          "targetPrice": {
                            "usd": "120000"
                          },
                          "changeToTarget": {
                            "usd": "25000",
                            "percentage": 26.32
                          }
                        }
                    """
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
                              "usd": null,
                              "btc": null
                            },
                            "valuationStatus": "UNAVAILABLE"
                          },
                          "targetPrice": {
                            "usd": "120000"
                          },
                          "changeToTarget": {
                            "usd": null,
                            "percentage": null
                          }
                        }
                    """
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid price target ID or target price",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Invalid target price",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Validation failed for request body",
                          "errors": ["Target price must be greater than zero"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Invalid price target ID",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Invalid value invalid-id for priceTargetId",
                          "errors": ["Invalid value invalid-id for priceTargetId"]
                        }
                    """
                ),
            ]
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Price target or associated crypto does not exist",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Price target not found",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Not Found",
                          "status": 404,
                          "detail": "Crypto price target with id 8c2c82e3-1d07-4d6c-bd78-071e265c5c3c not found",
                          "errors": ["Crypto price target with id 8c2c82e3-1d07-4d6c-bd78-071e265c5c3c not found"]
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
            ]
        )],
    )
    @ApiResponse(
        responseCode = "409",
        description = "Another target for this crypto already has the requested price",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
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
    fun updatePriceTarget(
        @Parameter(description = "Price target UUID")
        priceTargetId: UUID,
        @Valid
        request: UpdateCryptoPriceTargetRequest,
    ): ResponseEntity<CryptoPriceTargetResponse>

    @Operation(summary = "Delete a crypto price target")
    @ApiResponse(responseCode = "204", description = "Crypto price target deleted or already absent")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid price target ID",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid price target ID",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Invalid value invalid-id for priceTargetId",
                      "errors": ["Invalid value invalid-id for priceTargetId"]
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
    fun deletePriceTarget(
        @Parameter(description = "Price target UUID")
        priceTargetId: UUID,
    ): ResponseEntity<Unit>
}
