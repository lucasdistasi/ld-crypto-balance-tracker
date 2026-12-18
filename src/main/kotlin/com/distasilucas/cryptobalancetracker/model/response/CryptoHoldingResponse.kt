package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.util.UUID

data class CryptoHoldingResponse(
    val id: UUID,
    val coinGeckoId: String,
    val coinMarketCapId: Long,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Crypto quantity held as a normalized decimal string", example = "0.5")
    val holding: BigDecimal,
    val platformId: UUID,
)
