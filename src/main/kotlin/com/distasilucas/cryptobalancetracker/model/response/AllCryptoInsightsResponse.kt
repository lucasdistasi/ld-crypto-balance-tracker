package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "Insights for every owned crypto, aggregated across platforms")
data class AllCryptoInsightsResponse(
    @field:Schema(description = "Total USD balance of cryptos with a valid current price")
    val balances: CryptoInsightsBalanceResponse,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(
        description = "Present only when one or more owned cryptos could not be valued",
        nullable = true,
    )
    val valuation: CryptoInsightsValuationResponse? = null,

    @field:Schema(description = "One entry per crypto with positive holdings across all platforms")
    val cryptos: List<AllCryptoInsightResponse>,
)

@Schema(description = "Partial valuation metadata, present only when at least one crypto could not be valued")
data class CryptoInsightsValuationResponse(
    @field:Schema(description = "False because one or more owned cryptos could not be valued", example = "false")
    val complete: Boolean,

    @field:Schema(
        description = "Number of distinct owned cryptos with missing metadata or an invalid current USD price",
        example = "1",
        minimum = "1",
    )
    val unpricedCryptoCount: Int,
)

@Schema(description = "An owned crypto and its aggregate portfolio insights")
data class AllCryptoInsightResponse(
    @field:Schema(description = "CoinGecko crypto ID", example = "bitcoin")
    val coingeckoId: String,

    @field:Schema(description = "Full crypto name; null when metadata is unavailable", example = "Bitcoin", nullable = true)
    val name: String?,

    @field:Schema(description = "Crypto ticker symbol; null when metadata is unavailable", example = "BTC", nullable = true)
    val symbol: String?,

    @field:Schema(description = "Crypto image URL; null when unavailable", example = "https://example.com/bitcoin.png", nullable = true)
    val image: String?,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Total quantity held across all platforms as a normalized decimal string", example = "0.5")
    val quantity: BigDecimal,

    @field:Schema(description = "Current unit price in supported currencies; null values indicate unavailable prices")
    val price: CryptoInsightPriceResponse,

    @field:Schema(description = "Total USD balance; null when unavailable")
    val balances: CryptoInsightUsdValueResponse,

    @field:Schema(
        description = "Share of the valued total portfolio USD balance; null when this crypto could not be valued",
        example = "40",
        minimum = "0",
        maximum = "100",
        nullable = true,
    )
    val allocationPercentage: Double?,

    @field:Schema(description = "Available 24-hour, 7-day, and 30-day price changes; null when metadata is unavailable", nullable = true)
    val priceChange: AllCryptoPriceChangeResponse?,

    @field:Schema(
        description = "Historical average prices and PnL in USD; null when no summary is available",
        nullable = true,
    )
    val historicalSummary: CryptoHistoricalSummaryResponse? = null,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(
        description = "Present as UNAVAILABLE when this crypto could not be valued; absent when available",
        nullable = true,
    )
    val valuationStatus: CryptoValuationStatus?,
)

@Schema(description = "USD monetary value; null when it cannot be calculated")
data class CryptoInsightUsdValueResponse(
    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "USD value as a normalized decimal string", example = "10000", nullable = true)
    val usd: BigDecimal?,
)

@Schema(description = "Current crypto unit price in supported currencies")
data class CryptoInsightPriceResponse(
    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Current USD unit price as a normalized decimal string; null when unavailable", example = "10000", nullable = true)
    val usd: BigDecimal?,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Current BTC unit price passed through from ld-crypto-service; null when unavailable", example = "0.00005", nullable = true)
    val btc: BigDecimal? = null,
)

@Schema(description = "Crypto price change percentages")
data class AllCryptoPriceChangeResponse(
    @field:Schema(description = "24-hour price change percentage", example = "2.41")
    val changePercentageIn24h: Double,

    @field:Schema(description = "7-day price change percentage", example = "-1.2")
    val changePercentageIn7d: Double,

    @field:Schema(description = "30-day price change percentage", example = "8.73")
    val changePercentageIn30d: Double,
)

@Schema(description = "Whether the crypto has a valid current USD valuation")
enum class CryptoValuationStatus {
    UNAVAILABLE,
}
