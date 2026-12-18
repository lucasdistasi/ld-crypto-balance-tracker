package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.util.UUID

@Schema(description = "Platform portfolio distribution with a server-calculated Others aggregate")
data class PlatformDistributionResponse(
    @field:Schema(description = "Total portfolio balance denominated in supported currencies")
    val balances: PlatformDistributionBalanceResponse,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present only when one or more owned cryptos could not be valued", nullable = true)
    val valuation: CryptoInsightsValuationResponse? = null,

    @field:Schema(
        description = """
            Number of leading platforms to return individually in a distribution chart.
            The frontend can render the platforms and append others when it is not null.
        """,
        example = "10",
        minimum = "1",
    )
    val topPlatformsLimit: Int,

    @field:Schema(
        description = "Up to topPlatformsLimit platforms with positive crypto holdings, ordered by USD balance descending, allocation descending, then name and ID",
    )
    val platforms: List<PlatformDistributionPlatformResponse>,

    @field:Schema(
        description = "Aggregate of platforms ranked after topPlatformsLimit; null when there are no remaining platforms",
        nullable = true,
    )
    val others: PlatformDistributionOthersResponse?,
)

@Schema(description = "A platform's portfolio balance and allocation")
data class PlatformDistributionPlatformResponse(
    @field:Schema(description = "Unique platform ID")
    val id: UUID,

    @field:Schema(description = "Platform name", example = "BINANCE")
    val name: String,

    @field:Schema(description = "Platform type", example = "CEX")
    val type: String,

    val balances: PlatformDistributionBalanceResponse,

    @field:Schema(
        description = "Percentage of the total portfolio USD balance represented by this platform",
        example = "40",
        minimum = "0",
        maximum = "100",
    )
    val allocationPercentage: Double,
)

@Schema(description = "Aggregate of platform balances below the individual platform limit")
data class PlatformDistributionOthersResponse(
    @field:Schema(description = "Aggregate label", example = "Others")
    val name: String,

    val balances: PlatformDistributionBalanceResponse,

    @field:Schema(
        description = "Percentage of the total portfolio USD balance represented by this aggregate",
        example = "3.8",
        minimum = "0",
        maximum = "100",
    )
    val allocationPercentage: Double,

    @field:Schema(description = "Number of platforms represented by this aggregate", example = "2", minimum = "1")
    val platformCount: Int,
)

@Schema(description = "Balance denominated in supported currencies")
data class PlatformDistributionBalanceResponse(
    @field:NormalizedBigDecimal
    @field:Schema(
        type = "string",
        description = "USD balance as a normalized decimal string; null when no assets could be valued",
        example = "40000",
        nullable = true,
    )
    val usd: BigDecimal?,
)
