package com.distasilucas.cryptobalancetracker.model.response

import io.swagger.v3.oas.annotations.media.Schema
import java.util.*

@Schema(description = "Crypto balance and platform allocation insights")
data class CryptoInsightsResponse(
    val cryptoInfo: CryptoInsightsInfoResponse,

    @field:Schema(description = "Total quantity held across all platforms", example = "2.5")
    val quantity: String,
    val balances: CryptoInsightsBalanceResponse,
    val platforms: List<CryptoPlatformInsightResponse>,
)

@Schema(description = "Crypto metadata and current USD price")
data class CryptoInsightsInfoResponse(
    @field:Schema(description = "CoinGecko crypto ID", example = "ethereum")
    val coingeckoId: String,

    @field:Schema(description = "Full crypto name", example = "Ethereum")
    val name: String,

    @field:Schema(description = "Crypto ticker symbol", example = "ETH")
    val symbol: String,

    @field:Schema(description = "Crypto image URL", example = "https://example.com/ethereum.png", nullable = true)
    val image: String?,
    val price: CryptoInsightsPriceResponse,
)

@Schema(description = "Crypto unit price")
data class CryptoInsightsPriceResponse(
    @field:Schema(description = "Current USD price as a decimal string", example = "3500.00")
    val usd: String,
)

@Schema(description = "Crypto balance denominated in supported currencies")
data class CryptoInsightsBalanceResponse(
    @field:Schema(description = "USD balance as a decimal string", example = "8750.00")
    val usd: String,
)

@Schema(description = "A platform's holdings and allocation for this crypto")
data class CryptoPlatformInsightResponse(
    @field:Schema(description = "Unique platform ID")
    val platformId: UUID,

    @field:Schema(description = "Platform name", example = "BINANCE")
    val platformName: String,

    @field:Schema(description = "Quantity held on this platform as a decimal string", example = "1.75")
    val quantity: String,
    val balances: CryptoInsightsBalanceResponse,

    @field:Schema(
        description = "Percentage of this crypto's total USD balance held on this platform",
        example = "70.0",
        minimum = "0",
        maximum = "100",
    )
    val allocationPercentage: Double,
)
