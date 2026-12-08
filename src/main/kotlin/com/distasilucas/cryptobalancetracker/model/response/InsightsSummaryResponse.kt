package com.distasilucas.cryptobalancetracker.model.response

import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Summary of total balance, stablecoin liquidity, and top 24-hour performers")
data class InsightsSummaryResponse(
    val balances: SummaryBalancesResponse,
    val change24h: SummaryChange24hResponse,
    val topPerformers24h: SummaryTopPerformers24hResponse,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present only when one or more owned cryptos could not be valued", nullable = true)
    val valuation: CryptoInsightsValuationResponse? = null,
)

@Schema(description = "Portfolio balances")
data class SummaryBalancesResponse(
    val total: SummaryTotalBalanceResponse,

    @field:Schema(description = "USD value of known stablecoin holdings; null when it cannot be calculated", nullable = true)
    val liquidity: String?,
)

@Schema(description = "Portfolio total balance in supported currencies")
data class SummaryTotalBalanceResponse(
    @field:Schema(description = "Total USD balance; null when no owned crypto can be valued", nullable = true)
    val usd: String?,

    @field:Schema(description = "BTC-denominated balance; not available yet", nullable = true)
    val btc: String? = null,
)

@Schema(description = "Portfolio balance changes over the last 24 hours")
data class SummaryChange24hResponse(
    @field:Schema(description = "USD change; null when there is no comparison balance", nullable = true)
    val usd: SummaryCurrencyChangeResponse?,

    @field:Schema(description = "BTC change; not available yet", nullable = true)
    val btc: SummaryCurrencyChangeResponse? = null,
)

@Schema(description = "Balance change and percentage change in one currency")
data class SummaryCurrencyChangeResponse(
    @field:Schema(description = "Absolute change as a decimal string", example = "25.00")
    val amount: String,

    @field:Schema(description = "Percentage change", example = "8.47")
    val percentage: Double,
)

@Schema(description = "Best and worst owned non-stablecoin performers over 24 hours")
data class SummaryTopPerformers24hResponse(
    @field:Schema(description = "Highest 24-hour percentage performer; null when none qualify", nullable = true)
    val best: SummaryTopPerformerResponse?,

    @field:Schema(description = "Lowest 24-hour percentage performer; null when none qualify", nullable = true)
    val worst: SummaryTopPerformerResponse?,
)

@Schema(description = "An owned crypto and its current USD price and 24-hour percentage change")
data class SummaryTopPerformerResponse(
    @field:Schema(description = "CoinGecko crypto ID", example = "solana")
    val id: String,

    @field:Schema(description = "Crypto name", example = "Solana")
    val name: String,

    @field:Schema(description = "Ticker symbol", example = "SOL")
    val symbol: String,

    @field:Schema(description = "Image URL; null when unavailable", nullable = true)
    val image: String?,

    val price: CryptoInsightsPriceResponse,

    val change24h: SummaryPercentageChangeResponse,
)

@Schema(description = "Percentage change")
data class SummaryPercentageChangeResponse(
    @field:Schema(description = "24-hour percentage change", example = "5.65")
    val percentage: Double,
)
