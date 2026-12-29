package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.constants.PAGE_MIN
import com.distasilucas.cryptobalancetracker.constants.PAGE_MIN_MESSAGE
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MAX
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MAX_MESSAGE
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MIN
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MIN_MESSAGE
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalResponse
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.PageCryptoGoalResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.parameters.RequestBody as ApiRequestBody
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.http.ResponseEntity
import java.util.UUID

@Tag(name = "Goals", description = "Crypto quantity goals")
interface CryptoGoalControllerAPI {

    @Operation(operationId = "getCryptoGoals", summary = "Retrieve crypto goals for a page")
    @ApiResponse(
        responseCode = "200",
        description = "Requested page of crypto goals; an empty page still includes pagination metadata",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PageCryptoGoalResponse::class),
            examples = [
                ExampleObject(
                    name = "Current price available",
                    value = """
                    {
                      "page": 0,
                      "totalPages": 2,
                      "totalElements": 11,
                      "currentPageSize": 10,
                      "hasNextPage": true,
                      "hasPreviousPage": false,
                      "content": [
                        {
                          "id": "8c2c82e3-1d07-4d6c-bd78-071e265c5c3c",
                          "crypto": {
                            "coinGeckoId": "bitcoin",
                            "coinMarketCapId": 1,
                            "name": "Bitcoin",
                            "symbol": "BTC",
                            "image": "https://example.com/bitcoin.png"
                          },
                          "targetQuantity": "1.5",
                          "currentQuantity": "0.5",
                          "completionPercentage": 33.33,
                          "remainingQuantity": "1",
                          "remainingValue": {
                            "usd": "50000"
                          }
                        }
                      ]
                    }
                """,
                ),
                ExampleObject(
                    name = "Current price unavailable",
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
                            "image": null,
                            "valuationStatus": "UNAVAILABLE"
                          },
                          "targetQuantity": "1.5",
                          "currentQuantity": "0.5",
                          "completionPercentage": 33.33,
                          "remainingQuantity": "1",
                          "remainingValue": {
                            "usd": null
                          }
                        }
                      ]
                    }
                    """,
                ),
            ],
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
        description = "Crypto data is unavailable or missing for at least one goal on this page",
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
                      "detail": "Crypto metadata unavailable for goal crypto IDs: bitcoin",
                      "errors": ["Crypto metadata unavailable for goal crypto IDs: bitcoin"]
                    }
                """
            )]
        )],
    )
    fun getGoals(
        @Parameter(description = "Zero-based page number.", example = "0")
        @Min(value = PAGE_MIN, message = PAGE_MIN_MESSAGE)
        page: Int,
        @Parameter(description = "Page size; accepted range is 5 to 100.", example = "10")
        @Min(value = PAGE_SIZE_MIN, message = PAGE_SIZE_MIN_MESSAGE)
        @Max(value = PAGE_SIZE_MAX, message = PAGE_SIZE_MAX_MESSAGE)
        size: Int,
    ): ResponseEntity<PageCryptoGoalResponse>

    @Operation(operationId = "getCryptoGoal", summary = "Retrieve a crypto goal by ID")
    @ApiResponse(
        responseCode = "200",
        description = "Crypto goal retrieved successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoGoalResponse::class),
            examples = [
                ExampleObject(
                    name = "Current price available",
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
                      "targetQuantity": "1.5",
                      "currentQuantity": "0.5",
                      "completionPercentage": 33.33,
                      "remainingQuantity": "1",
                      "remainingValue": {
                        "usd": "50000"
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
                        "image": null,
                        "valuationStatus": "UNAVAILABLE"
                      },
                      "targetQuantity": "1.5",
                      "currentQuantity": "0.5",
                      "completionPercentage": 33.33,
                      "remainingQuantity": "1",
                      "remainingValue": {
                        "usd": null
                      }
                    }
                    """,
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid goal ID",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid goal ID",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Invalid value not-a-uuid for goalId",
                      "errors": ["Invalid value not-a-uuid for goalId"]
                    }
                """
            )]
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Goal does not exist",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Goal not found",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Not Found",
                      "status": 404,
                      "detail": "Crypto goal with id 8c2c82e3-1d07-4d6c-bd78-071e265c5c3c not found",
                      "errors": ["Crypto goal with id 8c2c82e3-1d07-4d6c-bd78-071e265c5c3c not found"]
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
        description = "Crypto metadata is unavailable for this goal",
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
                      "detail": "Crypto metadata unavailable for goal crypto IDs: bitcoin",
                      "errors": ["Crypto metadata unavailable for goal crypto IDs: bitcoin"]
                    }
                """
            )]
        )],
    )
    fun getGoalById(
        @Parameter(
            description = "Goal UUID.",
            example = "8c2c82e3-1d07-4d6c-bd78-071e265c5c3c",
            required = true,
        )
        goalId: UUID,
    ): ResponseEntity<CryptoGoalResponse>

    @Operation(operationId = "createCryptoGoal", summary = "Create a crypto goal")
    @ApiResponse(
        responseCode = "201",
        description = "Crypto goal created successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoGoalResponse::class),
            examples = [
                ExampleObject(
                    name = "Current price available",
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
                      "completionPercentage": 50,
                      "remainingQuantity": "0.5",
                      "remainingValue": {
                        "usd": "25000"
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
                        "image": null,
                        "valuationStatus": "UNAVAILABLE"
                      },
                      "targetQuantity": "1",
                      "currentQuantity": "0.5",
                      "completionPercentage": 50,
                      "remainingQuantity": "0.5",
                      "remainingValue": {
                        "usd": null
                      }
                    }
                    """,
                ),
            ],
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
            examples = [
                ExampleObject(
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
    fun saveGoal(
        @ApiRequestBody(
            required = true,
            content = [Content(
                mediaType = "application/json",
                schema = Schema(implementation = CreateCryptoGoalRequest::class),
                examples = [ExampleObject(
                    name = "goal",
                    value = """
                        {
                          "coinGeckoId": "bitcoin",
                          "coinMarketCapId": 1,
                          "targetQuantity": "0.33"
                        }
                    """
                )],
            )],
        )
        @Valid request: CreateCryptoGoalRequest,
    ): ResponseEntity<CryptoGoalResponse>

    @Operation(operationId = "updateCryptoGoal", summary = "Update a crypto goal's target quantity")
    @ApiResponse(
        responseCode = "200",
        description = "Crypto goal updated successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = CryptoGoalResponse::class),
            examples = [ExampleObject(
                name = "Current price available",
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
                      "targetQuantity": "1.5",
                      "currentQuantity": "0.5",
                      "completionPercentage": 33.33,
                      "remainingQuantity": "1",
                      "remainingValue": {
                        "usd": "50000"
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
                        "image": null,
                        "valuationStatus": "UNAVAILABLE"
                      },
                      "targetQuantity": "1.5",
                      "currentQuantity": "0.5",
                      "completionPercentage": 33.33,
                      "remainingQuantity": "1",
                      "remainingValue": {
                        "usd": null
                      }
                    }
                    """,
                ),
            ],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid goal ID or target quantity",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid target quantity",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Validation failed for request body",
                      "errors": ["Target quantity must be greater than zero"]
                    }
                """
            ), ExampleObject(
                name = "Invalid goal ID",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Invalid value not-a-uuid for goalId",
                      "errors": ["Invalid value not-a-uuid for goalId"]
                    }
                """
            )]
        )],
    )
    @ApiResponse(
        responseCode = "404",
        description = "Goal or associated crypto was not found",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Goal not found",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Not Found",
                      "status": 404,
                      "detail": "Crypto goal with id 8c2c82e3-1d07-4d6c-bd78-071e265c5c3c not found",
                      "errors": ["Crypto goal with id 8c2c82e3-1d07-4d6c-bd78-071e265c5c3c not found"]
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
    fun updateGoal(
        @Parameter(
            description = "Goal UUID.",
            example = "8c2c82e3-1d07-4d6c-bd78-071e265c5c3c",
            required = true,
        )
        goalId: UUID,
        @ApiRequestBody(
            required = true,
            content = [Content(
                mediaType = "application/json",
                schema = Schema(implementation = UpdateCryptoGoalRequest::class),
                examples = [ExampleObject(
                    name = "goal",
                    value = """
                        {
                          "targetQuantity": "1.5"
                        }
                    """
                )],
            )],
        )
        @Valid request: UpdateCryptoGoalRequest,
    ): ResponseEntity<CryptoGoalResponse>

    @Operation(operationId = "deleteCryptoGoal", summary = "Delete a crypto goal")
    @ApiResponse(responseCode = "204", description = "Crypto goal deleted or already absent")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid goal ID",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                name = "Invalid goal ID",
                value = """
                    {
                      "type": "about:blank",
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Invalid value not-a-uuid for goalId",
                      "errors": ["Invalid value not-a-uuid for goalId"]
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
    fun deleteGoal(
        @Parameter(
            description = "Goal UUID.",
            example = "8c2c82e3-1d07-4d6c-bd78-071e265c5c3c",
            required = true,
        )
        goalId: UUID,
    ): ResponseEntity<Unit>
}
