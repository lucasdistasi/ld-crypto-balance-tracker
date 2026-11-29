package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.constants.BASE_QUANTITY_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.FEE_AMOUNT_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_MAX_LENGTH
import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_SIZE
import com.distasilucas.cryptobalancetracker.constants.QUOTE_AMOUNT_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_POSITIVE
import com.distasilucas.cryptobalancetracker.model.TransactionType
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
        require(idempotencyKey.isNotBlank()) { IDEMPOTENCY_KEY_NOT_BLANK }
        require(idempotencyKey.length <= IDEMPOTENCY_KEY_MAX_LENGTH) {
            IDEMPOTENCY_KEY_SIZE.replace("{max}", IDEMPOTENCY_KEY_MAX_LENGTH.toString())
        }
        require(baseQuantity > BigDecimal.ZERO) { BASE_QUANTITY_POSITIVE }
        require(quoteAmount > BigDecimal.ZERO) { QUOTE_AMOUNT_POSITIVE }
        require(unitPrice > BigDecimal.ZERO) { UNIT_PRICE_POSITIVE }
    }
}

data class CryptoReference(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
) {
    init {
        require(coinGeckoId.isNotBlank()) { COINGECKO_ID_NOT_BLANK }
        require(coinMarketCapId > 0) { COIN_MARKET_CAP_ID_POSITIVE }
    }
}

data class FeeCommand(
    val amount: BigDecimal,
    val asset: CryptoReference,
    val deductedFromReceivedAmount: Boolean,
) {
    init {
        require(amount > BigDecimal.ZERO) { FEE_AMOUNT_POSITIVE }
    }
}
