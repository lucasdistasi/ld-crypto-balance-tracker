package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.validation.Trimmed
import com.distasilucas.cryptobalancetracker.validation.platform.ValidPlatformName
import io.swagger.v3.oas.annotations.media.Schema

data class PlatformRequest(
    @field:ValidPlatformName
    @field:Trimmed
    @field:Schema(
        description = "Name of the platform.",
        example = "Binance",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val name: String?,

    @field:Schema(
        description = "Type of the platform.",
        example = "CEX",
        allowableValues = ["HOT_WALLET", "COLD_WALLET", "CEX", "DEX"],
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val type: PlatformType
)
