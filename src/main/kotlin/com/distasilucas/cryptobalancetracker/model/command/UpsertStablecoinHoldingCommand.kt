package com.distasilucas.cryptobalancetracker.model.command

import java.math.BigDecimal
import java.util.UUID

data class UpsertStablecoinHoldingCommand(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val quantity: BigDecimal,
    val platformId: UUID,
)
