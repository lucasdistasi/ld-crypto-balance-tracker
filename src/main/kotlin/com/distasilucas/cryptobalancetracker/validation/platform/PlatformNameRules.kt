package com.distasilucas.cryptobalancetracker.validation.platform

import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_INVALID_CHARACTERS
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_MAX_LENGTH
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_MIN_LENGTH
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_PATTERN
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_NAME_SIZE

object PlatformNameRules {

    private val pattern = Regex(PLATFORM_NAME_PATTERN)

    fun violations(name: String?): List<String> = buildList {
        if (name.isNullOrBlank()) {
            add(PLATFORM_NAME_NOT_BLANK)
        }

        if (name != null && name.length !in PLATFORM_NAME_MIN_LENGTH..PLATFORM_NAME_MAX_LENGTH) {
            add(
                PLATFORM_NAME_SIZE
                    .replace("{min}", PLATFORM_NAME_MIN_LENGTH.toString())
                    .replace("{max}", PLATFORM_NAME_MAX_LENGTH.toString())
            )
        }

        if (name != null && !pattern.matches(name)) {
            add(PLATFORM_NAME_INVALID_CHARACTERS)
        }
    }
}
