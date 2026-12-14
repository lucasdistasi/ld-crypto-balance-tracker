package com.distasilucas.cryptobalancetracker.validation.crypto

import com.distasilucas.cryptobalancetracker.constants.BASE_ASSET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.BASE_QUANTITY_DIGITS
import com.distasilucas.cryptobalancetracker.constants.BASE_QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.BASE_QUANTITY_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_SIZE
import com.distasilucas.cryptobalancetracker.constants.FEE_AMOUNT_DIGITS
import com.distasilucas.cryptobalancetracker.constants.FEE_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.FEE_AMOUNT_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.FEE_ASSET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.FEE_DEDUCTED_FROM_RECEIVED_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.GOAL_TARGET_QUANTITY_DIGITS
import com.distasilucas.cryptobalancetracker.constants.GOAL_TARGET_QUANTITY_INVALID
import com.distasilucas.cryptobalancetracker.constants.GOAL_TARGET_QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.GOAL_TARGET_QUANTITY_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.HOLDING_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_MAX_LENGTH
import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_SIZE
import com.distasilucas.cryptobalancetracker.constants.OCCURRED_AT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.OCCURRED_AT_PAST_OR_PRESENT
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.PRICE_TARGET_DIGITS
import com.distasilucas.cryptobalancetracker.constants.PRICE_TARGET_INVALID
import com.distasilucas.cryptobalancetracker.constants.PRICE_TARGET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.PRICE_TARGET_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_DIGITS
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_TO_TRANSFER_DIGITS
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_TO_TRANSFER_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_TO_TRANSFER_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.QUOTE_AMOUNT_DIGITS
import com.distasilucas.cryptobalancetracker.constants.QUOTE_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUOTE_AMOUNT_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.QUOTE_ASSET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.SEND_FULL_QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.SIDE_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.TARGET_PLATFORM_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_DIGITS
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_POSITIVE
import com.distasilucas.cryptobalancetracker.model.TransactionType
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

object CryptoInputRules {

    fun stablecoinHoldingViolations(
        coinGeckoId: String?,
        coinMarketCapId: Long?,
        quantity: BigDecimal?,
        platformId: UUID?,
    ): List<String> = buildList {
        addAll(cryptoReferenceViolations(coinGeckoId, coinMarketCapId))
        addAll(
            decimalViolations(
                quantity,
                QUANTITY_NOT_NULL,
                QUANTITY_POSITIVE,
                QUANTITY_DIGITS,
                integerDigits = 20,
                fractionDigits = 18,
            )
        )
        if (platformId == null) add(PLATFORM_ID_NOT_NULL)
    }

    fun cryptoReferenceViolations(coinGeckoId: String?, coinMarketCapId: Long?): List<String> = buildList {
        if (coinGeckoId.isNullOrBlank()) {
            add(COINGECKO_ID_NOT_BLANK)
        }
        if (coinGeckoId != null && coinGeckoId.length > 255) {
            add(COINGECKO_ID_SIZE.replace("{max}", "255"))
        }
        if (coinMarketCapId == null) {
            add(COIN_MARKET_CAP_ID_NOT_NULL)
        } else if (coinMarketCapId <= 0) {
            add(COIN_MARKET_CAP_ID_POSITIVE)
        }
    }

    fun cryptoGoalViolations(
        coinGeckoId: String?,
        coinMarketCapId: Long?,
        targetQuantity: String?,
    ): List<String> = buildList {
        addAll(cryptoReferenceViolations(coinGeckoId, coinMarketCapId))
        addAll(cryptoGoalTargetQuantityViolations(targetQuantity))
    }

    fun cryptoPriceTargetViolations(
        coinGeckoId: String?,
        coinMarketCapId: Long?,
        targetPrice: String?,
    ): List<String> = buildList {
        addAll(cryptoReferenceViolations(coinGeckoId, coinMarketCapId))
        addAll(cryptoPriceTargetPriceViolations(targetPrice))
    }

    fun cryptoPriceTargetPriceViolations(targetPrice: String?): List<String> {
        if (targetPrice == null) {
            return listOf(PRICE_TARGET_NOT_NULL)
        }

        val parsedTargetPrice = targetPrice.toBigDecimalOrNull() ?: return listOf(PRICE_TARGET_INVALID)

        return decimalViolations(
            parsedTargetPrice,
            PRICE_TARGET_NOT_NULL,
            PRICE_TARGET_POSITIVE,
            PRICE_TARGET_DIGITS,
            integerDigits = 20,
            fractionDigits = 18,
        )
    }

    fun cryptoGoalTargetQuantityViolations(targetQuantity: String?): List<String> {
        if (targetQuantity == null) {
            return listOf(GOAL_TARGET_QUANTITY_NOT_NULL)
        }

        val parsedTargetQuantity = targetQuantity.toBigDecimalOrNull() ?: return listOf(GOAL_TARGET_QUANTITY_INVALID)

        return decimalViolations(
            parsedTargetQuantity,
            GOAL_TARGET_QUANTITY_NOT_NULL,
            GOAL_TARGET_QUANTITY_POSITIVE,
            GOAL_TARGET_QUANTITY_DIGITS,
            integerDigits = 20,
            fractionDigits = 18,
        )
    }

    fun feeViolations(
        amount: BigDecimal?,
        assetPresent: Boolean,
        deductedFromReceivedAmount: Boolean?,
    ): List<String> = buildList {
        addAll(feeAmountViolations(amount))
        if (!assetPresent) add(FEE_ASSET_NOT_NULL)
        if (deductedFromReceivedAmount == null) add(FEE_DEDUCTED_FROM_RECEIVED_AMOUNT_NOT_NULL)
    }

    fun transferRequestViolations(
        holdingId: UUID?,
        targetPlatformId: UUID?,
        quantityToTransfer: BigDecimal?,
        sendFullQuantity: Boolean?,
    ): List<String> = buildList {
        if (holdingId == null) add(HOLDING_ID_NOT_NULL)
        if (targetPlatformId == null) add(TARGET_PLATFORM_ID_NOT_NULL)
        if (sendFullQuantity == null) add(SEND_FULL_QUANTITY_NOT_NULL)
        addAll(transferQuantityViolations(quantityToTransfer))
    }

    fun transferFeeViolations(
        amount: BigDecimal?,
        assetPresent: Boolean,
    ): List<String> = buildList {
        addAll(feeAmountViolations(amount))
        if (!assetPresent) add(FEE_ASSET_NOT_NULL)
    }

    fun transferCommandViolations(
        idempotencyKey: String,
        quantityToTransfer: BigDecimal,
    ): List<String> = buildList {
        addAll(idempotencyKeyViolations(idempotencyKey))
        addAll(transferQuantityViolations(quantityToTransfer))
    }

    private fun transferQuantityViolations(value: BigDecimal?) = decimalViolations(
        value,
        QUANTITY_TO_TRANSFER_NOT_NULL,
        QUANTITY_TO_TRANSFER_POSITIVE,
        QUANTITY_TO_TRANSFER_DIGITS,
        integerDigits = 20,
        fractionDigits = 18,
    )

    private fun feeAmountViolations(value: BigDecimal?) = decimalViolations(
        value,
        FEE_AMOUNT_NOT_NULL,
        FEE_AMOUNT_POSITIVE,
        FEE_AMOUNT_DIGITS,
        integerDigits = 20,
        fractionDigits = 18,
    )

    fun transactionRequestViolations(
        platformId: UUID?,
        side: TransactionType?,
        occurredAt: LocalDateTime?,
        baseAssetPresent: Boolean,
        quoteAssetPresent: Boolean,
        baseQuantity: BigDecimal?,
        quoteAmount: BigDecimal?,
        unitPrice: BigDecimal?,
    ): List<String> = buildList {
        if (platformId == null) add(PLATFORM_ID_NOT_NULL)
        if (side == null) add(SIDE_NOT_NULL)
        if (occurredAt == null) {
            add(OCCURRED_AT_NOT_NULL)
        } else if (occurredAt.isAfter(LocalDateTime.now())) {
            add(OCCURRED_AT_PAST_OR_PRESENT)
        }
        if (!baseAssetPresent) add(BASE_ASSET_NOT_NULL)
        if (!quoteAssetPresent) add(QUOTE_ASSET_NOT_NULL)
        addAll(
            decimalViolations(
                baseQuantity,
                BASE_QUANTITY_NOT_NULL,
                BASE_QUANTITY_POSITIVE,
                BASE_QUANTITY_DIGITS,
                integerDigits = 20,
                fractionDigits = 18,
            )
        )
        addAll(
            decimalViolations(
                quoteAmount,
                QUOTE_AMOUNT_NOT_NULL,
                QUOTE_AMOUNT_POSITIVE,
                QUOTE_AMOUNT_DIGITS,
                integerDigits = 10,
                fractionDigits = 18,
            )
        )
        addAll(
            decimalViolations(
                unitPrice,
                UNIT_PRICE_NOT_NULL,
                UNIT_PRICE_POSITIVE,
                UNIT_PRICE_DIGITS,
                integerDigits = 20,
                fractionDigits = 18,
            )
        )
    }

    fun recordTransactionCommandViolations(
        idempotencyKey: String,
        baseQuantity: BigDecimal,
        platformId: UUID,
        quoteAmount: BigDecimal,
        occurredAt: LocalDateTime,
        side: TransactionType,
        unitPrice: BigDecimal,
    ): List<String> = buildList {
        addAll(idempotencyKeyViolations(idempotencyKey))
        addAll(
            transactionRequestViolations(
                platformId = platformId,
                side = side,
                occurredAt = occurredAt,
                baseAssetPresent = true,
                quoteAssetPresent = true,
                baseQuantity = baseQuantity,
                quoteAmount = quoteAmount,
                unitPrice = unitPrice,
            )
        )
    }

    fun idempotencyKeyViolations(value: String?): List<String> = buildList {
        if (value.isNullOrBlank()) {
            add(IDEMPOTENCY_KEY_NOT_BLANK)
        }
        if (value != null && value.length > IDEMPOTENCY_KEY_MAX_LENGTH) {
            add(IDEMPOTENCY_KEY_SIZE.replace("{max}", IDEMPOTENCY_KEY_MAX_LENGTH.toString()))
        }
    }

    private fun decimalViolations(
        value: BigDecimal?,
        notNullMessage: String,
        positiveMessage: String,
        digitsMessage: String,
        integerDigits: Int,
        fractionDigits: Int,
    ): List<String> {
        if (value == null) return listOf(notNullMessage)

        return buildList {
            if (value <= BigDecimal.ZERO) {
                add(positiveMessage)
            }

            val actualIntegerDigits = (value.precision() - value.scale()).coerceAtLeast(0)
            val actualFractionDigits = value.scale().coerceAtLeast(0)
            if (actualIntegerDigits > integerDigits || actualFractionDigits > fractionDigits) {
                add(
                    digitsMessage
                        .replace("{integer}", integerDigits.toString())
                        .replace("{fraction}", fractionDigits.toString())
                )
            }
        }
    }
}
