package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.util.UUID

@Schema(description = "A saved crypto price target")
data class CryptoPriceTargetResponse(
    @field:Schema(description = "Unique price target ID")
    val id: UUID,

    val crypto: CryptoPriceTargetCryptoResponse,

    val targetPrice: CryptoPriceTargetValueResponse,

    val changeToTarget: CryptoPriceTargetChangeResponse,
)

@Schema(description = "Crypto identity, metadata, and current unit price in USD and BTC")
data class CryptoPriceTargetCryptoResponse(
    @field:Schema(description = "CoinGecko ID", example = "bitcoin")
    val coinGeckoId: String,

    @field:Schema(description = "CoinMarketCap ID", example = "1")
    val coinMarketCapId: Long,

    @field:Schema(description = "Full crypto name", example = "Bitcoin")
    val name: String,

    @field:Schema(description = "Crypto ticker symbol", example = "BTC")
    val symbol: String,

    @field:Schema(description = "Crypto image URL", nullable = true)
    val image: String?,

    val price: CryptoPriceTargetCurrentPriceResponse,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(
        description = "Present as UNAVAILABLE when the current USD price could not be used",
        nullable = true,
    )
    val valuationStatus: CryptoValuationStatus? = null,
)

@Schema(description = "Price value in USD")
data class CryptoPriceTargetValueResponse(
    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Target price in USD as a normalized decimal string", example = "100000")
    val usd: BigDecimal,
)

@Schema(description = "Current crypto price in supported currencies")
data class CryptoPriceTargetCurrentPriceResponse(
    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Current USD price as a normalized decimal string; null when unavailable", example = "5", nullable = true)
    val usd: BigDecimal?,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Current BTC price passed through from ld-crypto-service; null when unavailable", example = "0.00005", nullable = true)
    val btc: BigDecimal? = null,
)

@Schema(description = "Signed price change required for the current price to reach the target")
data class CryptoPriceTargetChangeResponse(
    @field:NormalizedBigDecimal
    @field:Schema(
        type = "string",
        description = "Signed USD price difference to the target as a normalized decimal string; null when unavailable",
        example = "5",
        nullable = true,
    )
    val usd: BigDecimal?,

    @field:Schema(
        description = "Signed percentage change required from the current price to reach the target, rounded to two decimals",
        example = "100",
        nullable = true,
    )
    val percentage: Double?,
)
