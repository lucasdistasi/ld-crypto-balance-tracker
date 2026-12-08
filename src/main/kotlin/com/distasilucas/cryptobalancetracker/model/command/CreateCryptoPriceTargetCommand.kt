package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.PRICE_TARGET_NOT_NULL
import com.distasilucas.cryptobalancetracker.validation.crypto.CryptoInputRules
import java.math.BigDecimal

data class CreateCryptoPriceTargetCommand(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val targetPrice: BigDecimal,
) {
    init {
        val violations = CryptoInputRules.cryptoPriceTargetViolations(
            coinGeckoId = coinGeckoId,
            coinMarketCapId = coinMarketCapId,
            targetPrice = targetPrice.toPlainString(),
        )
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(
            coinGeckoId: String?,
            coinMarketCapId: Long?,
            targetPrice: String?,
        ): CreateCryptoPriceTargetCommand {
            val parsedTargetPrice = targetPrice?.toBigDecimalOrNull()
            val violations = CryptoInputRules.cryptoPriceTargetViolations(
                coinGeckoId = coinGeckoId,
                coinMarketCapId = coinMarketCapId,
                targetPrice = targetPrice,
            )
            require(violations.isEmpty()) { violations.first() }

            return CreateCryptoPriceTargetCommand(
                coinGeckoId = requireNotNull(coinGeckoId) { COINGECKO_ID_NOT_BLANK },
                coinMarketCapId = requireNotNull(coinMarketCapId) { COIN_MARKET_CAP_ID_NOT_NULL },
                targetPrice = requireNotNull(parsedTargetPrice) { PRICE_TARGET_NOT_NULL },
            )
        }
    }
}
