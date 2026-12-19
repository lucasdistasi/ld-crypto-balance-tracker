package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import io.swagger.v3.oas.annotations.media.Schema
import java.io.Serializable
import java.math.BigDecimal
import java.time.LocalDate

@Schema(description = "Historical portfolio balances denominated in BTC")
data class HistoricalBtcBalanceResponse(
    @field:Schema(description = "Sampled daily BTC balances; null when a snapshot has no valid BTC valuation")
    val balances: List<BtcDateBalance>,

    @field:Schema(
        description = "Percentage change between the first and last sampled dates with valid BTC balances; null when fewer than two are available",
        nullable = true,
    )
    val percentageChange: Double?,

    @field:NormalizedBigDecimal
    @field:Schema(
        type = "string",
        description = "Absolute BTC change between the first and last sampled dates with valid BTC balances; null when fewer than two are available",
        nullable = true,
    )
    val absoluteChange: BigDecimal?,
) : Serializable

@Schema(description = "A sampled portfolio balance denominated in BTC")
data class BtcDateBalance(
    @field:Schema(description = "Date of the balance snapshot", example = "2026-12-02")
    val date: LocalDate,

    @field:NormalizedBigDecimal
    @field:Schema(
        type = "string",
        description = "BTC balance as a normalized decimal string; null when the snapshot has no valid BTC valuation",
        example = "0.01234567",
        nullable = true,
    )
    val balance: BigDecimal?,
) : Serializable
