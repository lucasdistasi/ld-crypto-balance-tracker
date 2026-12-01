package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.constants.BASE_ASSET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.BASE_QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.FEE_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.FEE_ASSET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.FEE_DEDUCTED_FROM_RECEIVED_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.OCCURRED_AT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUOTE_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUOTE_ASSET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.SIDE_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_NOT_NULL
import com.distasilucas.cryptobalancetracker.model.TransactionType
import com.distasilucas.cryptobalancetracker.validation.crypto.CryptoInputRules
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

data class RecordCryptoTransactionCommand(
    val idempotencyKey: String,
    val crypto: CryptoReference,
    val baseQuantity: BigDecimal,
    val platformId: UUID,
    val quoteAmount: BigDecimal,
    val occurredAt: LocalDateTime,
    val side: TransactionType,
    val stablecoin: CryptoReference,
    val unitPrice: BigDecimal,
    val fee: FeeCommand?,
) {
    init {
        val violations = CryptoInputRules.recordTransactionCommandViolations(
            idempotencyKey = idempotencyKey,
            baseQuantity = baseQuantity,
            platformId = platformId,
            quoteAmount = quoteAmount,
            occurredAt = occurredAt,
            side = side,
            unitPrice = unitPrice,
        )
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(
            idempotencyKey: String,
            crypto: CryptoReference?,
            baseQuantity: BigDecimal?,
            platformId: UUID?,
            quoteAmount: BigDecimal?,
            occurredAt: LocalDateTime?,
            side: TransactionType?,
            stablecoin: CryptoReference?,
            unitPrice: BigDecimal?,
            fee: FeeCommand?,
        ): RecordCryptoTransactionCommand {
            return RecordCryptoTransactionCommand(
                idempotencyKey = idempotencyKey,
                crypto = requireNotNull(crypto) { BASE_ASSET_NOT_NULL },
                baseQuantity = requireNotNull(baseQuantity) { BASE_QUANTITY_NOT_NULL },
                platformId = requireNotNull(platformId) { PLATFORM_ID_NOT_NULL },
                quoteAmount = requireNotNull(quoteAmount) { QUOTE_AMOUNT_NOT_NULL },
                occurredAt = requireNotNull(occurredAt) { OCCURRED_AT_NOT_NULL },
                side = requireNotNull(side) { SIDE_NOT_NULL },
                stablecoin = requireNotNull(stablecoin) { QUOTE_ASSET_NOT_NULL },
                unitPrice = requireNotNull(unitPrice) { UNIT_PRICE_NOT_NULL },
                fee = fee,
            )
        }
    }
}

data class CryptoReference(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
) {
    init {
        val violations = CryptoInputRules.cryptoReferenceViolations(coinGeckoId, coinMarketCapId)
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(coinGeckoId: String?, coinMarketCapId: Long?): CryptoReference {
            return CryptoReference(
                coinGeckoId = requireNotNull(coinGeckoId) { COINGECKO_ID_NOT_BLANK },
                coinMarketCapId = requireNotNull(coinMarketCapId) { COIN_MARKET_CAP_ID_NOT_NULL },
            )
        }
    }
}

data class FeeCommand(
    val amount: BigDecimal,
    val asset: CryptoReference,
    val deductedFromReceivedAmount: Boolean,
) {
    init {
        val violations = CryptoInputRules.feeViolations(
            amount = amount,
            assetPresent = true,
            deductedFromReceivedAmount = deductedFromReceivedAmount,
        )
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(
            amount: BigDecimal?,
            asset: CryptoReference?,
            deductedFromReceivedAmount: Boolean?,
        ): FeeCommand {
            return FeeCommand(
                amount = requireNotNull(amount) { FEE_AMOUNT_NOT_NULL },
                asset = requireNotNull(asset) { FEE_ASSET_NOT_NULL },
                deductedFromReceivedAmount = requireNotNull(deductedFromReceivedAmount) {
                    FEE_DEDUCTED_FROM_RECEIVED_AMOUNT_NOT_NULL
                },
            )
        }
    }
}
