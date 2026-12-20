package com.distasilucas.cryptobalancetracker.model

import java.math.BigDecimal
import java.util.UUID

data class CryptoHoldingDetails(
    val id: UUID,
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val cryptoName: String,
    val cryptoTicker: String,
    val cryptoImage: String?,
    val holding: BigDecimal,
    val platformName: String,
)
