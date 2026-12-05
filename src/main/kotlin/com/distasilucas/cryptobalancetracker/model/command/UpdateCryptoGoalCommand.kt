package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.constants.GOAL_TARGET_QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.validation.crypto.CryptoInputRules
import java.math.BigDecimal

data class UpdateCryptoGoalCommand(
    val targetQuantity: BigDecimal,
) {
    init {
        val violations = CryptoInputRules.cryptoGoalTargetQuantityViolations(targetQuantity.toPlainString())
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(targetQuantity: String?): UpdateCryptoGoalCommand {
            val parsedTargetQuantity = targetQuantity?.toBigDecimalOrNull()
            val violations = CryptoInputRules.cryptoGoalTargetQuantityViolations(targetQuantity)
            require(violations.isEmpty()) { violations.first() }

            return UpdateCryptoGoalCommand(
                targetQuantity = requireNotNull(parsedTargetQuantity) { GOAL_TARGET_QUANTITY_NOT_NULL },
            )
        }
    }
}
