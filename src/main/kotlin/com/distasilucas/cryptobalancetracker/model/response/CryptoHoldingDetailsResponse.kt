package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.util.UUID

data class CryptoHoldingDetailsResponse(
    @field:Schema(description = "Unique holding ID")
    val id: UUID,

    @field:Schema(description = "CoinGecko crypto ID", example = "bitcoin")
    val coinGeckoId: String,

    @field:Schema(description = "CoinMarketCap crypto ID", example = "1")
    val coinMarketCapId: Long,

    @field:Schema(description = "Crypto name", example = "Bitcoin")
    val cryptoName: String,

    @field:Schema(description = "Crypto ticker", example = "BTC")
    val cryptoTicker: String,

    @field:Schema(description = "Crypto image URL", nullable = true)
    val cryptoImage: String?,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Crypto quantity held as a normalized decimal string", example = "0.5")
    val holding: BigDecimal,

    @field:Schema(description = "Platform name", example = "BINANCE")
    val platformName: String,
)
