package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.validation.crypto.ValidCryptoReferenceRequest
import io.swagger.v3.oas.annotations.media.Schema

@ValidCryptoReferenceRequest
@Schema(description = "CoinGecko and CoinMarketCap IDs for an asset")
data class AssetRequest(
    @field:Schema(
        description = "The asset's CoinGecko ID",
        example = "ethereum",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val coingeckoId: String?,

    @field:Schema(
        description = "The asset's CoinMarketCap ID",
        example = "1027",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val coinMarketCapId: Long?,
)
