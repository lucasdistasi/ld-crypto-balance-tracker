package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.validation.DecimalStringDeserializer
import com.distasilucas.cryptobalancetracker.validation.crypto.ValidUpdateCryptoGoalRequest
import io.swagger.v3.oas.annotations.media.Schema
import tools.jackson.databind.annotation.JsonDeserialize

@ValidUpdateCryptoGoalRequest
@Schema(description = "Request to update a crypto goal's target quantity")
data class UpdateCryptoGoalRequest(
    @field:JsonDeserialize(using = DecimalStringDeserializer::class)
    @field:Schema(
        description = "Positive target quantity as a decimal string, up to 20 integer and 18 fraction digits",
        example = "1.5",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val targetQuantity: String?,
)
