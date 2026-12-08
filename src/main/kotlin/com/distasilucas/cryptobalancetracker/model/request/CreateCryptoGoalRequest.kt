package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.validation.DecimalStringDeserializer
import com.distasilucas.cryptobalancetracker.validation.StrictLongDeserializer
import com.distasilucas.cryptobalancetracker.validation.Trimmed
import com.distasilucas.cryptobalancetracker.validation.crypto.ValidCreateCryptoGoalRequest
import io.swagger.v3.oas.annotations.media.Schema
import tools.jackson.databind.annotation.JsonDeserialize

@ValidCreateCryptoGoalRequest
@Schema(description = "Request to create a quantity-based crypto goal")
data class CreateCryptoGoalRequest(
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
        description = "Positive target quantity as a decimal string, up to 20 integer and 18 fraction digits",
        example = "0.33",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val targetQuantity: String?,
)
