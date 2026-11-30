package com.distasilucas.cryptobalancetracker.model

import java.math.BigDecimal

data class CryptoTransactionHolding(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val name: String,
    val ticker: String,
    val holding: BigDecimal,
    val image: String? = null,
)
