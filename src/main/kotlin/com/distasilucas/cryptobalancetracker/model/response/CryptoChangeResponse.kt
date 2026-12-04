package com.distasilucas.cryptobalancetracker.model.response

import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "A crypto's current price and price change")
data class CryptoChangeResponse(
    @field:Schema(description = "CoinGecko crypto ID")
    val coingeckoId: String,

    @field:Schema(description = "Crypto ticker; null when metadata is unavailable", nullable = true)
    val symbol: String?,

    @field:Schema(description = "Current USD unit price; null when unavailable", nullable = true)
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
