package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import io.swagger.v3.oas.annotations.media.Schema
import java.io.Serializable
import java.math.BigDecimal

data class BalanceSummaryResponse(
    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Current total balance as a normalized decimal string", example = "320.1")
    val balance: BigDecimal,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Net change in balance over the last 24 hours as a normalized decimal string", example = "25")
    val netChange24h: BigDecimal,

    @field:Schema(description = "Percentage change over the last 24 hours", example = "8.47")
    val percentChange24h: Double,
) : Serializable {

    constructor(balance: BigDecimal, netChange24h: BigDecimal, percentChange24h: BigDecimal) : this(
        balance,
        netChange24h,
        percentChange24h.toDouble(),
    )
}
