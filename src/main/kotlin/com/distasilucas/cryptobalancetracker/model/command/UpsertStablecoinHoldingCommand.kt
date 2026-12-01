package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.validation.crypto.CryptoInputRules
import java.math.BigDecimal
import java.util.UUID

data class UpsertStablecoinHoldingCommand(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val quantity: BigDecimal,
    val platformId: UUID,
) {
    init {
        val violations = CryptoInputRules.stablecoinHoldingViolations(
            coinGeckoId = coinGeckoId,
            coinMarketCapId = coinMarketCapId,
            quantity = quantity,
            platformId = platformId,
        )
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(
            coinGeckoId: String?,
            coinMarketCapId: Long?,
            quantity: BigDecimal?,
            platformId: UUID?,
        ): UpsertStablecoinHoldingCommand {
            return UpsertStablecoinHoldingCommand(
                coinGeckoId = requireNotNull(coinGeckoId) { COINGECKO_ID_NOT_BLANK },
                coinMarketCapId = requireNotNull(coinMarketCapId) { COIN_MARKET_CAP_ID_NOT_NULL },
                quantity = requireNotNull(quantity) { QUANTITY_NOT_NULL },
                platformId = requireNotNull(platformId) { PLATFORM_ID_NOT_NULL },
            )
        }
    }
}
