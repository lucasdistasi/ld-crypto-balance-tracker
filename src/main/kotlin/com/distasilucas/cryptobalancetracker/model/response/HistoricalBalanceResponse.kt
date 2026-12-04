package com.distasilucas.cryptobalancetracker.model.response

import java.io.Serializable
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

data class HistoricalBalanceResponse(
    val balances: List<DateBalance>,
    val percentageChange: Double,
    val absoluteChange: String,
) : Serializable {

    constructor(balances: List<DateBalance>, percentageChange: BigDecimal, absoluteChange: BigDecimal) : this(
        balances,
        percentageChange.toDouble(),
        absoluteChange.setScale(2, RoundingMode.HALF_UP).toPlainString(),
    )
}

data class DateBalance(
    val date: LocalDate,
    val balance: String,
) : Serializable {

    constructor(date: LocalDate, balance: BigDecimal) : this(
        date,
        balance.setScale(2, RoundingMode.HALF_UP).toPlainString(),
    )
}
