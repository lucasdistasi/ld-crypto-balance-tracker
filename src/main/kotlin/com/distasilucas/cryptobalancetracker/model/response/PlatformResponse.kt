package com.distasilucas.cryptobalancetracker.model.response

import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

@Schema(description = "Represents a platform returned by the API")
data class PlatformResponse(
    @Schema(
        description = "Unique identifier of the platform.",
        example = "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60"
    )
    val id: UUID,

    @Schema(
        description = "Name of the platform.",
        example = "Binance"
    )
    val name: String,

    @Schema(
        description = "Type of the platform.",
        example = "CEX",
        allowableValues = ["HOT_WALLET", "COLD_WALLET", "CEX", "DEX"]
    )
    val type: String,

    @Schema(
        description = "Whether this platform can be edited. False when it has associated crypto holdings.",
        example = "true"
    )
    val canEdit: Boolean,

    @Schema(
        description = "Whether this platform can be deleted. False when it has associated crypto holdings.",
        example = "true"
    )
    val canDelete: Boolean
)
