package com.distasilucas.cryptobalancetracker.model.response

import com.fasterxml.jackson.annotation.JsonInclude
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Top crypto balances with valuation completeness metadata")
data class TopCryptosResponse(
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present only when one or more owned cryptos could not be valued", nullable = true)
    val valuation: CryptoInsightsValuationResponse? = null,
    val cryptos: List<TopCryptoBalanceResponse>,
)

@Schema(description = "Crypto price changes with valuation completeness metadata")
data class CryptoChangesResponse(
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present only when one or more owned cryptos could not be valued", nullable = true)
    val valuation: CryptoInsightsValuationResponse? = null,
    val cryptos: List<CryptoChangeResponse>,
)

@Schema(description = "All platform balances with valuation completeness metadata")
data class PlatformsBalanceInsightsResponse(
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    @field:Schema(description = "Present only when one or more owned cryptos could not be valued", nullable = true)
    val valuation: CryptoInsightsValuationResponse? = null,
    val platforms: List<PlatformBalanceInsightResponse>,
)
