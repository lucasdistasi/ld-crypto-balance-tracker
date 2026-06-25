package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.validation.Trimmed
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
    var name: String?
)