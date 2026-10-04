package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.validation.Trimmed
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class PlatformRequest(
    @field:NotBlank(message = "Platform name cannot be null or blank")
    @field:Size(min = 1, max = 64, message = "Platform name must be between {min} and {max} characters")
    @field:Pattern(
        regexp = "^[A-Za-z0-9 ]+$",
        message = "Platform name contains invalid characters"
    )
    @field:Trimmed
    val name: String?,

    @field:Schema(
        description = "Type of the platform.",
        example = "CEX",
        allowableValues = ["HOT_WALLET", "COLD_WALLET", "CEX", "DEX"],
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val type: PlatformType
)
