package com.distasilucas.cryptobalancetracker.model.external.crypto

import com.fasterxml.jackson.annotation.JsonProperty

data class CryptoResponse(
    val name: String,

    @JsonProperty("id")
    val coingeckoId: String,
    val symbol: String,
    val image: String?,
    val price: String,
    val priceChange: PriceChange,
    val isStablecoin: Boolean,
)

data class PriceChange(
    val changePercentageIn1h: Double,
    val changePercentageIn24h: Double,
    val changePercentageIn7d: Double,
    val changePercentageIn30d: Double,
)
