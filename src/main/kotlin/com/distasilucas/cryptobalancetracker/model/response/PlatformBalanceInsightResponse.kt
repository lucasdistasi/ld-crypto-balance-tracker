package com.distasilucas.cryptobalancetracker.model.response

import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

@Schema(description = "A platform's portfolio balance and allocation for the all-platform table")
data class PlatformBalanceInsightResponse(
    @field:Schema(description = "Unique platform ID")
    val id: UUID,

    @field:Schema(description = "Platform name", example = "BINANCE")
    val name: String,

    @field:Schema(description = "Platform type", example = "CEX")
    val type: String,

    val balances: PlatformInsightsBalanceResponse,

    @field:Schema(
        description = "Percentage of the total portfolio USD balance represented by this platform",
        example = "40.0",
        minimum = "0",
        maximum = "100",
        nullable = true,
    )
    val allocationPercentage: Double?,
)
