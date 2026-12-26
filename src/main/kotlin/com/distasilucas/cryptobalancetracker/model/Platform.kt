package com.distasilucas.cryptobalancetracker.model

import java.util.UUID

data class Platform(
    val id: UUID,
    val name: String,
    val type: PlatformType,
)
