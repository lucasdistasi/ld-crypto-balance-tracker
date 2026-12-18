package com.distasilucas.cryptobalancetracker.model

import java.math.BigDecimal
import java.util.UUID

data class CryptoPriceTarget(
    val id: UUID?,
    val crypto: CryptoPriceTargetCrypto,
    val targetPrice: BigDecimal,
    val currentPriceUsd: BigDecimal?,
    val currentPriceBtc: BigDecimal? = null,
    val changeToTargetUsd: BigDecimal?,
    val changeToTargetPercentage: Double?,
    val usdPriceAvailable: Boolean,
)

data class CryptoPriceTargetCrypto(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val name: String,
    val symbol: String,
    val image: String?,
)
