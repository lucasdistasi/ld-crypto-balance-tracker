package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.validation.PlatformNameRules

data class PlatformCommand(
    val name: String,
    val type: PlatformType,
) {
    init {
        val violations = PlatformNameRules.violations(name)
        require(violations.isEmpty()) { violations.first() }
    }
}
