package com.distasilucas.cryptobalancetracker.model

import java.math.BigDecimal
import java.util.UUID

data class CryptoGoal(
    val id: UUID?,
    val crypto: CryptoGoalCrypto,
    val targetQuantity: BigDecimal,
    val currentQuantity: BigDecimal,
    val completionPercentage: Double,
    val remainingQuantity: BigDecimal,
    val remainingValueUsd: BigDecimal?,
    val usdPriceAvailable: Boolean,
)

data class CryptoGoalCrypto(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val name: String,
    val symbol: String,
    val image: String?,
)
