package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "Full crypto portfolio distribution with a server-calculated Others aggregate")
data class CryptoDistributionResponse(
    @field:Schema(description = "Total portfolio balance denominated in supported currencies")
    val balances: CryptoDistributionBalanceResponse,

    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present only when one or more owned cryptos could not be valued", nullable = true)
    val valuation: CryptoInsightsValuationResponse? = null,

    @field:Schema(
        description = """
            Number of leading entries in cryptos to show individually in a distribution chart.
            The frontend can split cryptos after this many entries and append others when it is not null.
        """,
        example = "10",
        minimum = "1",
    )
    val topCryptosLimit: Int,

    @field:Schema(
        description = "Up to topCryptosLimit positive cryptos, ordered by USD balance descending, allocation descending, then name and CoinGecko ID",
    )
    val cryptos: List<CryptoDistributionCryptoResponse>,

    @field:Schema(
        description = "Aggregate of cryptos ranked after topCryptosLimit; null when there are no remaining cryptos",
        nullable = true,
    )
    val others: CryptoDistributionOthersResponse?,
)

@Schema(description = "A crypto's portfolio balance and allocation")
data class CryptoDistributionCryptoResponse(
    @field:Schema(description = "CoinGecko crypto ID", example = "bitcoin")
    val coingeckoId: String,

    @field:Schema(description = "Full crypto name", example = "Bitcoin")
    val name: String,

    @field:Schema(description = "Crypto ticker symbol", example = "BTC")
    val symbol: String,

    @field:Schema(description = "Crypto image URL", example = "https://example.com/bitcoin.png", nullable = true)
    val image: String?,

    val balances: CryptoDistributionBalanceResponse,

    @field:Schema(
        description = "Percentage of the total portfolio USD balance represented by this crypto",
        example = "40",
        minimum = "0",
        maximum = "100",
    )
    val allocationPercentage: Double,
)

@Schema(description = "Aggregate of all crypto balances below the individual crypto limit")
data class CryptoDistributionOthersResponse(
    @field:Schema(description = "Aggregate label", example = "Others")
    val name: String,

    val balances: CryptoDistributionBalanceResponse,

    @field:Schema(
        description = "Percentage of the total portfolio USD balance represented by this aggregate",
        example = "3.8",
        minimum = "0",
        maximum = "100",
    )
    val allocationPercentage: Double,

    @field:Schema(description = "Number of individual cryptos represented by this aggregate", example = "4", minimum = "1")
    val cryptoCount: Int,
)

@Schema(description = "Balance denominated in supported currencies")
data class CryptoDistributionBalanceResponse(
    @field:NormalizedBigDecimal
    @field:Schema(
        type = "string",
        description = "USD balance as a normalized decimal string; null when no assets could be valued",
        example = "40000",
        nullable = true,
    )
    val usd: BigDecimal?,
)
