package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_INVALID_CHARACTERS
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_MAX_LENGTH
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_MIN_LENGTH
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_PATTERN
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_SIZE
import com.distasilucas.cryptobalancetracker.model.PlatformType

private val platformNamePattern = Regex(PLATFORM_NAME_PATTERN)

data class PlatformCommand(
    val name: String,
    val type: PlatformType,
) {
    init {
        require(name.isNotBlank()) { PLATFORM_NAME_NOT_BLANK }
        require(name.length in PLATFORM_NAME_MIN_LENGTH..PLATFORM_NAME_MAX_LENGTH) {
            PLATFORM_NAME_SIZE
                .replace("{min}", PLATFORM_NAME_MIN_LENGTH.toString())
                .replace("{max}", PLATFORM_NAME_MAX_LENGTH.toString())
        }
        require(platformNamePattern.matches(name)) { PLATFORM_NAME_INVALID_CHARACTERS }
    }
}
