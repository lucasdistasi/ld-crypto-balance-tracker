package com.distasilucas.cryptobalancetracker.model.response

import java.io.Serializable
import java.math.BigDecimal
import java.math.RoundingMode

data class BalanceSummaryResponse(
    val balance: String,
    val netChange24h: String,
    val percentChange24h: Double,
) : Serializable {

    constructor(
        balance: BigDecimal,
        netChange24h: BigDecimal,
        percentChange24h: BigDecimal,
    ) : this(
        balance = balance.setScale(2, RoundingMode.HALF_UP).toPlainString(),
        netChange24h = netChange24h.setScale(2, RoundingMode.HALF_UP).toPlainString(),
        percentChange24h = percentChange24h.toDouble(),
    )
}
