package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.util.UUID

@Schema(description = "Platform balance and crypto allocation insights")
data class PlatformInsightsResponse(
    val platformInfo: PlatformInsightsInfoResponse,

    @field:Schema(description = "Total platform balance denominated in USD and BTC")
    val balances: PlatformInsightsTotalBalanceResponse,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present only when one or more cryptos on this platform could not be valued", nullable = true)
    val valuation: CryptoInsightsValuationResponse? = null,

    @field:Schema(
        description = "Number of leading cryptos to show individually in a chart; the cryptos list still contains all entries",
        example = "10",
        minimum = "1",
    )
    val topCryptosLimit: Int = 10,

    @field:Schema(
        description = "All positive crypto holdings, ordered by USD balance descending, allocation descending, then name and CoinGecko ID",
    )
    val cryptos: List<PlatformCryptoInsightResponse>,

    @field:Schema(
        description = "Aggregate of cryptos ranked after topCryptosLimit; null when there are no remaining cryptos",
        nullable = true,
    )
    val others: PlatformCryptosOthersInsightResponse? = null,
)

@Schema(description = "Platform metadata")
data class PlatformInsightsInfoResponse(
    @field:Schema(description = "Unique platform ID")
    val id: UUID,

    @field:Schema(description = "Platform name", example = "BINANCE")
    val name: String,

    @field:Schema(description = "Platform type", example = "CEX")
    val type: String,
)

@Schema(description = "Platform balance denominated in supported currencies")
data class PlatformInsightsBalanceResponse(
    @field:NormalizedBigDecimal
    @field:Schema(
        type = "string",
        description = "USD balance as a normalized decimal string; null when no holdings could be valued",
        example = "10000",
        nullable = true,
    )
    val usd: BigDecimal?,
)

@Schema(description = "Total platform balance denominated in USD and BTC")
data class PlatformInsightsTotalBalanceResponse(
    @field:NormalizedBigDecimal
    @field:Schema(
        type = "string",
        description = "USD balance as a normalized decimal string; null when no holdings could be valued",
        example = "10000",
        nullable = true,
    )
    val usd: BigDecimal?,

    @field:NormalizedBigDecimal
    @field:Schema(
        type = "string",
        description = "BTC-denominated balance as a normalized decimal string; null when holdings exist but none has a valid BTC price; zero for an empty platform",
        example = "0.125",
        nullable = true,
    )
    val btc: BigDecimal? = null,
)

@Schema(description = "A crypto holding and its allocation on a platform")
data class PlatformCryptoInsightResponse(
    @field:Schema(description = "Unique holding ID")
    val holdingId: UUID,

    @field:Schema(description = "CoinGecko crypto ID", example = "bitcoin")
    val coingeckoId: String,

    @field:Schema(description = "Full crypto name; null when metadata is unavailable", example = "Bitcoin", nullable = true)
    val name: String?,

    @field:Schema(description = "Crypto ticker symbol; null when metadata is unavailable", example = "BTC", nullable = true)
    val symbol: String?,

    @field:Schema(description = "Crypto image URL", example = "https://example.com/bitcoin.png", nullable = true)
    val image: String?,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Quantity held on this platform as a normalized decimal string", example = "0.5")
    val quantity: BigDecimal,

    @field:Schema(description = "USD balance as a decimal string", example = "35000")
    val balances: PlatformInsightsBalanceResponse,

    @field:Schema(
        description = "Percentage of the platform's total USD balance held in this crypto",
        example = "70",
        minimum = "0",
        maximum = "100",
        nullable = true,
    )
    val allocationPercentage: Double?,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present as UNAVAILABLE when this crypto could not be valued", nullable = true)
    val valuationStatus: CryptoValuationStatus? = null,
)

@Schema(description = "Aggregate of crypto holdings below the chart's individual-crypto limit")
data class PlatformCryptosOthersInsightResponse(
    @field:Schema(description = "Aggregate label", example = "Others")
    val name: String,

    val balances: PlatformInsightsBalanceResponse,

    @field:Schema(
        description = "Percentage of the platform's total USD balance represented by this aggregate",
        example = "3.8",
        minimum = "0",
        maximum = "100",
    )
    val allocationPercentage: Double,

    @field:Schema(description = "Number of cryptos represented by this aggregate", example = "4", minimum = "1")
    val cryptoCount: Int,
)
