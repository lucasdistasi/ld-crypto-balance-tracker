package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.DateRange
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBalanceResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity

@Tag(name = "Date Balance Controller", description = "Historical crypto balance queries")
interface DateBalanceControllerAPI {

    @Operation(
        summary = "Retrieve historical crypto balances",
        description = """
            Returns balance points sampled across the requested date range, along with the percentage
            and absolute change between the first and last returned points. Defaults to ONE_WEEK.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = """
            Historical balances returned. If fewer than two sampled points exist, the balances list is empty
            and both change values are zero.
        """,
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = HistoricalBalanceResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "balances": [
                        {
                          "date": "2026-11-25",
                          "balance": "1172.00"
                        },
                        {
                          "date": "2026-12-02",
                          "balance": "1234.50"
                        }
                      ],
                      "percentageChange": 5.33,
                      "absoluteChange": "62.50"
                    }
                """,
            )],
        )],
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid dateRange value",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "title": "Bad Request",
                      "status": 400,
                      "detail": "Invalid value 'INVALID' for parameter 'dateRange'. Expected one of: [LAST_DAY, THREE_DAYS, ONE_WEEK, ONE_MONTH, THREE_MONTHS, SIX_MONTHS, ONE_YEAR, ALL]",
                      "errors": ["Invalid value 'INVALID' for parameter 'dateRange'. Expected one of: [LAST_DAY, THREE_DAYS, ONE_WEEK, ONE_MONTH, THREE_MONTHS, SIX_MONTHS, ONE_YEAR, ALL]"]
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
        )],
    )
    fun retrieveDatesBalance(
        @Parameter(
            description = "Predefined date range. Defaults to ONE_WEEK.",
            required = false,
            schema = Schema(defaultValue = "ONE_WEEK"),
            examples = [
                ExampleObject(name = "LAST_DAY", value = "LAST_DAY"),
                ExampleObject(name = "THREE_DAYS", value = "THREE_DAYS"),
                ExampleObject(name = "ONE_WEEK", value = "ONE_WEEK"),
                ExampleObject(name = "ONE_MONTH", value = "ONE_MONTH"),
                ExampleObject(name = "THREE_MONTHS", value = "THREE_MONTHS"),
                ExampleObject(name = "SIX_MONTHS", value = "SIX_MONTHS"),
                ExampleObject(name = "ONE_YEAR", value = "ONE_YEAR"),
                ExampleObject(name = "ALL", value = "ALL"),
            ],
        )
        dateRange: DateRange,
    ): ResponseEntity<HistoricalBalanceResponse>
}
