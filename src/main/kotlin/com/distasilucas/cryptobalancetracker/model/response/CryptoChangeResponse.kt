package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "A crypto's current price and price change")
data class CryptoChangeResponse(
    @field:Schema(description = "CoinGecko crypto ID")
    val coingeckoId: String,

    @field:Schema(description = "Crypto ticker; null when metadata is unavailable", nullable = true)
    val symbol: String?,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Current USD unit price as a normalized decimal string; null when unavailable", example = "67250.25", nullable = true)
    val price: BigDecimal?,

    @field:Schema(description = "24-hour price change percentage; null when metadata is unavailable", nullable = true)
    val percentageChange: Double?,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(
        description = "Present as UNAVAILABLE when current price or metadata is unavailable; absent when available",
        nullable = true,
    )
    val valuationStatus: CryptoValuationStatus?,
)
