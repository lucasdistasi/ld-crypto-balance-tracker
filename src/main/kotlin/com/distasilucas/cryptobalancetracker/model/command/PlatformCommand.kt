package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_NOT_BLANK
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.validation.platform.PlatformNameRules

data class PlatformCommand(
    val name: String,
    val type: PlatformType,
) {
    init {
        val violations = PlatformNameRules.violations(name)
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(name: String?, type: PlatformType): PlatformCommand {
            return PlatformCommand(
                name = requireNotNull(name) { PLATFORM_NAME_NOT_BLANK },
                type = type,
            )
        }
    }
}
