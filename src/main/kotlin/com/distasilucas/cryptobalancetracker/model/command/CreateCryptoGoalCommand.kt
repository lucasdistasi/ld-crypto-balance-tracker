package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.GOAL_TARGET_QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.validation.crypto.CryptoInputRules
import java.math.BigDecimal

data class CreateCryptoGoalCommand(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val targetQuantity: BigDecimal,
) {
    init {
        val violations = CryptoInputRules.cryptoGoalViolations(
            coinGeckoId = coinGeckoId,
            coinMarketCapId = coinMarketCapId,
            targetQuantity = targetQuantity.toPlainString(),
        )
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(
            coinGeckoId: String?,
            coinMarketCapId: Long?,
            targetQuantity: String?,
        ): CreateCryptoGoalCommand {
            val parsedTargetQuantity = targetQuantity?.toBigDecimalOrNull()
            val violations = CryptoInputRules.cryptoGoalViolations(
                coinGeckoId = coinGeckoId,
                coinMarketCapId = coinMarketCapId,
                targetQuantity = targetQuantity,
            )
            require(violations.isEmpty()) { violations.first() }

            return CreateCryptoGoalCommand(
                coinGeckoId = requireNotNull(coinGeckoId) { COINGECKO_ID_NOT_BLANK },
                coinMarketCapId = requireNotNull(coinMarketCapId) { COIN_MARKET_CAP_ID_NOT_NULL },
                targetQuantity = requireNotNull(parsedTargetQuantity) { GOAL_TARGET_QUANTITY_NOT_NULL },
            )
        }
    }
}
