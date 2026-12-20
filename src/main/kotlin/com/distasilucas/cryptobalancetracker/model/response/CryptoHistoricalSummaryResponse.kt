package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "Historical average prices and PnL for a crypto, in USD")
data class CryptoHistoricalSummaryResponse(
    @field:Schema(description = "Average buy and sell prices")
    val averageBuySellPrice: CryptoHistoricalAverageBuySellPriceResponse,

    @field:Schema(description = "Realized and unrealized PnL")
    val historicalPnl: CryptoHistoricalPnlResponse,
)

@Schema(description = "Average crypto buy and sell prices in USD")
data class CryptoHistoricalAverageBuySellPriceResponse(
    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Average buy price as a normalized decimal string", example = "50000")
    val averageBuyPrice: BigDecimal,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Average sell price as a normalized decimal string", example = "55000")
    val averageSellPrice: BigDecimal,
)

@Schema(description = "Realized and unrealized crypto PnL in USD")
data class CryptoHistoricalPnlResponse(
    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Realized net PnL as a normalized decimal string", example = "500")
    val realizedNet: BigDecimal,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Realized PnL percentage as a normalized decimal string", example = "16.67")
    val realizedPct: BigDecimal,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Unrealized net PnL as a normalized decimal string", example = "1500")
    val unrealizedNet: BigDecimal,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Unrealized PnL percentage as a normalized decimal string", example = "16.67")
    val unrealizedPct: BigDecimal,
)
