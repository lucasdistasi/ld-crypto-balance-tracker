package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.DateRange
import com.distasilucas.cryptobalancetracker.model.response.BalanceSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBtcBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBalanceResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity

@Tag(name = "Balance", description = "Balance summaries and history")
interface DateBalanceControllerAPI {

    @Operation(
        operationId = "getTotalBalance",
        summary = "Retrieve the total crypto balance and 24-hour change",
        description = "Returns today's USD balance, its net change from yesterday, and its percentage change.",
    )
    @ApiResponse(
        responseCode = "200",
        description = "Balance summary returned successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = BalanceSummaryResponse::class),
            examples = [ExampleObject(
                name = "Success",
                value = """
                    {
                      "balance": "320.1",
                      "netChange24h": "25",
                      "percentChange24h": 8.47
                    }
                """,
            )],
        )],
    )
    @ApiResponse(responseCode = "204", description = "No current balance or holdings exist")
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
    fun retrieveBalanceSummary(): ResponseEntity<BalanceSummaryResponse>

    @Operation(
        operationId = "getHistoricalBalances",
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
                name = "Success",
                value = """
                    {
                      "balances": [
                        {
                          "date": "2026-11-25",
                          "balance": "1172"
                        },
                        {
                          "date": "2026-12-02",
                          "balance": "1234.5"
                        }
                      ],
                      "percentageChange": 5.33,
                      "absoluteChange": "62.5"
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
                name = "Invalid dateRange",
                value = """
                    {
                      "type": "about:blank",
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
    fun retrieveDatesBalance(
        @Parameter(
            description = "Predefined historical range. Defaults to ONE_WEEK.",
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

    @Operation(
        operationId = "getHistoricalBtcBalances",
        summary = "Retrieve historical BTC crypto balances",
        description = """
            Returns BTC balance points sampled over the requested date range, using the same sampling rules as
            GET /v1/insights/dates-balances. Dates with no BTC valuation are retained with a null balance and logged
            at INFO. Percentage and absolute changes are calculated between the first and last valued points and are
            null when fewer than two valued points exist. Defaults to ONE_WEEK.
        """,
    )
    @ApiResponse(
        responseCode = "200",
        description = "Historical BTC balances returned, including dates with unavailable BTC valuations",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = HistoricalBtcBalanceResponse::class),
            examples = [ExampleObject(
                name = "Historical BTC balances",
                value = """
                    {
                      "balances": [
                        {
                          "date": "2026-11-25",
                          "balance": "0.0035"
                        },
                        {
                          "date": "2026-11-29",
                          "balance": null
                        },
                        {
                          "date": "2026-12-02",
                          "balance": "0.004"
                        }
                      ],
                      "percentageChange": 14.29,
                      "absoluteChange": "0.0005"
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
                name = "Invalid dateRange",
                value = """
                    {
                      "type": "about:blank",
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
    fun retrieveBtcDatesBalance(
        @Parameter(
            description = "Predefined historical range. Defaults to ONE_WEEK.",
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
    ): ResponseEntity<HistoricalBtcBalanceResponse>
}
