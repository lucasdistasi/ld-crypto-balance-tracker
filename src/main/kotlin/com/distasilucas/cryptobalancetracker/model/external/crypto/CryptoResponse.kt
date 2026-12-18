package com.distasilucas.cryptobalancetracker.model.external.crypto

import com.fasterxml.jackson.annotation.JsonProperty
import java.math.BigDecimal

data class CryptoResponse(
    val name: String,

    @JsonProperty("id")
    val coingeckoId: String,
    val symbol: String,
    val image: String?,
    val price: Price,
    val priceChange: PriceChange,
    val stablecoin: Boolean,
)

data class Price(
    val usd: BigDecimal,
    val btc: BigDecimal?,
)

data class PriceChange(
    val changePercentageIn1h: Double,
    val changePercentageIn24h: Double,
    val changePercentageIn7d: Double,
    val changePercentageIn30d: Double,
)
