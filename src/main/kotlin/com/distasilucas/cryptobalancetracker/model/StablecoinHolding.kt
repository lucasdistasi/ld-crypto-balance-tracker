package com.distasilucas.cryptobalancetracker.model

import java.math.BigDecimal
import java.util.UUID

data class StablecoinHolding(
    val id: UUID,
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val holding: BigDecimal,
    val platformId: UUID,
)
