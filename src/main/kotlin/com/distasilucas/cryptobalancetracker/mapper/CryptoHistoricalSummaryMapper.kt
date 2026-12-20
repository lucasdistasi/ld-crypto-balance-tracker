package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.model.external.transaction.HistoricalCryptoSummaryResponse as ExternalHistoricalCryptoSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHistoricalAverageBuySellPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHistoricalPnlResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHistoricalSummaryResponse

fun ExternalHistoricalCryptoSummaryResponse.toResponse() = CryptoHistoricalSummaryResponse(
    averageBuySellPrice = CryptoHistoricalAverageBuySellPriceResponse(
        averageBuyPrice = averageBuySellPrice.averageBuyPrice.toBigDecimal(),
        averageSellPrice = averageBuySellPrice.averageSellPrice.toBigDecimal(),
    ),
    historicalPnl = CryptoHistoricalPnlResponse(
        realizedNet = historicalPnl.realizedNet.toBigDecimal(),
        realizedPct = historicalPnl.realizedPct.toBigDecimal(),
        unrealizedNet = historicalPnl.unrealizedNet.toBigDecimal(),
        unrealizedPct = historicalPnl.unrealizedPct.toBigDecimal(),
    ),
)
