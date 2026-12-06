package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.validation.DecimalStringDeserializer
import com.distasilucas.cryptobalancetracker.validation.crypto.ValidUpdateCryptoPriceTargetRequest
import io.swagger.v3.oas.annotations.media.Schema
import tools.jackson.databind.annotation.JsonDeserialize

@ValidUpdateCryptoPriceTargetRequest
@Schema(description = "Request to update a crypto price target's USD price")
data class UpdateCryptoPriceTargetRequest(
    @field:JsonDeserialize(using = DecimalStringDeserializer::class)
    @field:Schema(
        description = "Positive target price in USD as a decimal string, up to 20 integer and 18 fraction digits",
        example = "100000.00",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val targetPrice: String?,
)
