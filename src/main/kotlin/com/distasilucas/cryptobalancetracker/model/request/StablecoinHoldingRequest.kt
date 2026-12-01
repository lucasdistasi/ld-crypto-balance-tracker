package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.validation.crypto.ValidStablecoinHoldingRequest
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.util.UUID

@ValidStablecoinHoldingRequest
data class StablecoinHoldingRequest(
    @field:Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    val coinGeckoId: String?,

    @field:Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    val coinMarketCapId: Long?,

    @field:Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    val quantity: BigDecimal?,

    @field:Schema(requiredMode = Schema.RequiredMode.REQUIRED)
    val platformId: UUID?,
)
