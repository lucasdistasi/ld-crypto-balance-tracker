package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.util.UUID

@Schema(description = "A crypto goal with current holdings and progress")
data class CryptoGoalResponse(
    @field:Schema(description = "Unique goal ID")
    val id: UUID,

    val crypto: CryptoGoalCryptoResponse,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Target crypto quantity as a normalized decimal string", example = "0.33")
    val targetQuantity: BigDecimal,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Current quantity held across all platforms as a normalized decimal string", example = "0.11")
    val currentQuantity: BigDecimal,

    @field:Schema(
        description = "Completion percentage rounded to two decimals; reaches 100 only when the target is met",
        example = "33.33",
        minimum = "0",
        maximum = "100",
    )
    val completionPercentage: Double,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Quantity still needed to reach the goal as a normalized decimal string", example = "0.22")
    val remainingQuantity: BigDecimal,

    val remainingValue: CryptoGoalValueResponse,
)

@Schema(description = "Crypto identity and metadata for a goal")
data class CryptoGoalCryptoResponse(
    @field:Schema(description = "CoinGecko ID", example = "bitcoin")
    val coinGeckoId: String,

    @field:Schema(description = "CoinMarketCap ID", example = "1")
    val coinMarketCapId: Long,

    @field:Schema(description = "Crypto name", example = "Bitcoin")
    val name: String,

    @field:Schema(description = "Crypto ticker", example = "BTC")
    val symbol: String,

    @field:Schema(description = "Crypto image URL", nullable = true)
    val image: String?,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(
        description = "Present as UNAVAILABLE when the current USD price could not be used",
        nullable = true,
    )
    val valuationStatus: CryptoValuationStatus? = null,
)

@Schema(description = "Value of the remaining goal quantity")
data class CryptoGoalValueResponse(
    @field:NormalizedBigDecimal
    @field:Schema(
        type = "string",
        description = "Remaining goal value in USD as a normalized decimal string, or null when the current price is unavailable",
        example = "13200",
        nullable = true,
    )
    val usd: BigDecimal?,
)
