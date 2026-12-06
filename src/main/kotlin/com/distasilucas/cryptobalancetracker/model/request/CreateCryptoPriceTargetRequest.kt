package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.validation.DecimalStringDeserializer
import com.distasilucas.cryptobalancetracker.validation.StrictLongDeserializer
import com.distasilucas.cryptobalancetracker.validation.Trimmed
import com.distasilucas.cryptobalancetracker.validation.crypto.ValidCreateCryptoPriceTargetRequest
import io.swagger.v3.oas.annotations.media.Schema
import tools.jackson.databind.annotation.JsonDeserialize

@ValidCreateCryptoPriceTargetRequest
@Schema(description = "Request to create a USD price target for a crypto")
data class CreateCryptoPriceTargetRequest(
    @field:Trimmed
    @field:Schema(
        description = "The asset's CoinGecko ID",
        example = "bitcoin",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val coinGeckoId: String?,

    @field:Schema(
        description = "The asset's positive CoinMarketCap ID",
        example = "1",
        requiredMode = Schema.RequiredMode.REQUIRED,
        minimum = "1",
    )
    @field:JsonDeserialize(using = StrictLongDeserializer::class)
    val coinMarketCapId: Long?,

    @field:JsonDeserialize(using = DecimalStringDeserializer::class)
    @field:Schema(
        description = "Positive target price in USD as a decimal string, up to 20 integer and 18 fraction digits",
        example = "100000.00",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val targetPrice: String?,
)
