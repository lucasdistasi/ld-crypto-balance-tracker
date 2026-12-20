package com.distasilucas.cryptobalancetracker.model.external.transaction

data class HistoricalCryptoSummaryResponse(
    val averageBuySellPrice: HistoricalAverageBuySellPriceResponse,
    val historicalPnl: HistoricalPnlResponse,
)

data class HistoricalAverageBuySellPriceResponse(
    val averageBuyPrice: String,
    val averageSellPrice: String,
)

data class HistoricalPnlResponse(
    val realizedNet: String,
    val realizedPct: String,
    val unrealizedNet: String,
    val unrealizedPct: String,
)
