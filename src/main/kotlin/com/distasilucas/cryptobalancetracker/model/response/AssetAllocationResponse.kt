package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "Portfolio allocation grouped into Bitcoin, stablecoins, and altcoins")
data class AssetAllocationResponse(
    @field:Schema(description = "The three asset categories, including categories with no holdings")
    val assets: List<AssetAllocationItemResponse>,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present only when one or more owned cryptos could not be fully valued", nullable = true)
    val valuation: CryptoInsightsValuationResponse? = null,
)

@Schema(description = "A portfolio asset category and its balances and allocation")
data class AssetAllocationItemResponse(
    @field:Schema(
        description = "Asset category: bitcoin, stablecoins, or altcoins",
        example = "bitcoin",
        allowableValues = ["bitcoin", "stablecoins", "altcoins"],
    )
    val type: String,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "USD balance as a normalized decimal string; null when unavailable", nullable = true)
    val balanceUsd: BigDecimal?,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "BTC balance as a normalized decimal string; null when unavailable", nullable = true)
    val balanceBtc: BigDecimal?,

    @field:Schema(
        description = "Share of the valued portfolio USD balance; null when the category cannot be valued",
        example = "54.09",
        minimum = "0",
        maximum = "100",
        nullable = true,
    )
    val allocationPercentage: Double?,
)
