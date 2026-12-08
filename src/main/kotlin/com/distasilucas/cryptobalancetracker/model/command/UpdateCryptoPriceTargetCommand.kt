package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.constants.PRICE_TARGET_NOT_NULL
import com.distasilucas.cryptobalancetracker.validation.crypto.CryptoInputRules
import java.math.BigDecimal

data class UpdateCryptoPriceTargetCommand(
    val targetPrice: BigDecimal,
) {
    init {
        val violations = CryptoInputRules.cryptoPriceTargetPriceViolations(targetPrice.toPlainString())
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(targetPrice: String?): UpdateCryptoPriceTargetCommand {
            val parsedTargetPrice = targetPrice?.toBigDecimalOrNull()
            val violations = CryptoInputRules.cryptoPriceTargetPriceViolations(targetPrice)
            require(violations.isEmpty()) { violations.first() }

            return UpdateCryptoPriceTargetCommand(
                targetPrice = requireNotNull(parsedTargetPrice) { PRICE_TARGET_NOT_NULL },
            )
        }
    }
}
