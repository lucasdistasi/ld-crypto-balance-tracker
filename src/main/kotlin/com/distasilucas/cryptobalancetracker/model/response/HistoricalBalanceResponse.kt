package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import io.swagger.v3.oas.annotations.media.Schema
import java.io.Serializable
import java.math.BigDecimal
import java.time.LocalDate

data class HistoricalBalanceResponse(
    val balances: List<DateBalance>,
    val percentageChange: Double,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Absolute balance change as a normalized decimal string", example = "62.5")
    val absoluteChange: BigDecimal,
) : Serializable {

    constructor(balances: List<DateBalance>, percentageChange: BigDecimal, absoluteChange: BigDecimal) : this(
        balances,
        percentageChange.toDouble(),
        absoluteChange,
    )
}

data class DateBalance(
    val date: LocalDate,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Balance on this date as a normalized decimal string", example = "1234.5")
    val balance: BigDecimal,
) : Serializable
