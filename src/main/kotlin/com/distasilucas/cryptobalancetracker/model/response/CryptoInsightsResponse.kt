package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.util.*

@Schema(description = "Crypto balance and platform allocation insights")
data class CryptoInsightsResponse(
    val cryptoInfo: CryptoInsightsInfoResponse,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Total quantity held across all platforms as a normalized decimal string", example = "2.5")
    val quantity: BigDecimal,
    val balances: CryptoInsightsDetailedBalanceResponse,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present only when this crypto could not be valued", nullable = true)
    val valuation: CryptoInsightsValuationResponse? = null,

    @field:Schema(
        description = "Number of leading platforms to show individually in a chart; the platforms list still contains all entries",
        example = "10",
        minimum = "1",
    )
    val topPlatformsLimit: Int = 10,

    @field:Schema(
        description = "All positive platform allocations, ordered by USD balance descending, allocation descending, then platform name and ID",
    )
    val platforms: List<CryptoPlatformInsightResponse>,

    @field:Schema(
        description = "Aggregate of platforms ranked after topPlatformsLimit; null when there are no remaining platforms",
        nullable = true,
    )
    val others: CryptoPlatformsOthersInsightResponse? = null,
)

@Schema(description = "Crypto metadata and current unit price in USD and BTC")
data class CryptoInsightsInfoResponse(
    @field:Schema(description = "CoinGecko crypto ID", example = "ethereum")
    val coingeckoId: String,

    @field:Schema(description = "Full crypto name; null when metadata is unavailable", example = "Ethereum", nullable = true)
    val name: String?,

    @field:Schema(description = "Crypto ticker symbol; null when metadata is unavailable", example = "ETH", nullable = true)
    val symbol: String?,

    @field:Schema(description = "Crypto image URL", example = "https://example.com/ethereum.png", nullable = true)
    val image: String?,
    val price: CryptoInsightsPriceResponse,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present as UNAVAILABLE when this crypto could not be valued", nullable = true)
    val valuationStatus: CryptoValuationStatus? = null,
)

@Schema(description = "Crypto unit price in supported currencies")
data class CryptoInsightsPriceResponse(
    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Current USD price as a normalized decimal string; null when unavailable", example = "3500", nullable = true)
    val usd: BigDecimal?,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Current BTC price passed through from ld-crypto-service; null when unavailable", example = "0.00005", nullable = true)
    val btc: BigDecimal? = null,
)

@Schema(description = "Crypto balance denominated in supported currencies")
data class CryptoInsightsBalanceResponse(
    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "USD balance as a normalized decimal string; null when unavailable", example = "8750", nullable = true)
    val usd: BigDecimal?,
)

@Schema(description = "Crypto balance denominated in USD and BTC")
data class CryptoInsightsDetailedBalanceResponse(
    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "USD balance as a normalized decimal string; null when unavailable", example = "8750", nullable = true)
    val usd: BigDecimal?,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "BTC balance as a normalized decimal string; null when the BTC price is unavailable", example = "0.21875783", nullable = true)
    val btc: BigDecimal? = null,
)

@Schema(description = "A platform's holdings and allocation for this crypto")
data class CryptoPlatformInsightResponse(
    @field:Schema(description = "Unique platform ID")
    val platformId: UUID,

    @field:Schema(
        description = "Unique holding ID for this crypto on the platform; use as the source ID for transfers",
        example = "22fe40f0-8266-4cf5-bc99-0c25bb08f82c",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val holdingId: UUID,

    @field:Schema(description = "Platform name", example = "BINANCE")
    val platformName: String,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Quantity held on this platform as a normalized decimal string", example = "1.75")
    val quantity: BigDecimal,
    val balances: CryptoInsightsDetailedBalanceResponse,

    @field:Schema(
        description = "Percentage of this crypto's total USD balance held on this platform",
        example = "70",
        minimum = "0",
        maximum = "100",
        nullable = true,
    )
    val allocationPercentage: Double?,
)

@Schema(description = "Aggregate of platform allocations below the chart's individual-platform limit")
data class CryptoPlatformsOthersInsightResponse(
    @field:Schema(description = "Aggregate label", example = "Others")
    val name: String,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Total quantity of this crypto held on the aggregated platforms as a normalized decimal string", example = "0.5")
    val quantity: BigDecimal,

    val balances: CryptoInsightsDetailedBalanceResponse,

    @field:Schema(
        description = "Percentage of this crypto's total USD balance held on the aggregated platforms",
        example = "3.8",
        minimum = "0",
        maximum = "100",
        nullable = true,
    )
    val allocationPercentage: Double?,

    @field:Schema(description = "Number of platforms represented by this aggregate", example = "2", minimum = "1")
    val platformCount: Int,
)
