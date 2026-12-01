package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_INVALID_CHARACTERS
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_MAX_LENGTH
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_MIN_LENGTH
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_PATTERN
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_SIZE
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.validation.Trimmed
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class PlatformRequest(
    @field:NotBlank(message = PLATFORM_NAME_NOT_BLANK)
    @field:Size(
        min = PLATFORM_NAME_MIN_LENGTH,
        max = PLATFORM_NAME_MAX_LENGTH,
        message = PLATFORM_NAME_SIZE
    )
    @field:Pattern(
        regexp = PLATFORM_NAME_PATTERN,
        message = PLATFORM_NAME_INVALID_CHARACTERS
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
