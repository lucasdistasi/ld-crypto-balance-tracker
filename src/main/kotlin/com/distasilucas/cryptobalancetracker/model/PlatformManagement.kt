package com.distasilucas.cryptobalancetracker.model

data class PlatformManagement(
    val platform: Platform,
    val canEdit: Boolean,
    val canDelete: Boolean,
)
