package com.distasilucas.cryptobalancetracker.model.response

import java.math.BigDecimal
import java.util.UUID

data class CryptoHoldingResponse(
    val id: UUID,
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val holding: BigDecimal,
    val platformId: UUID,
)