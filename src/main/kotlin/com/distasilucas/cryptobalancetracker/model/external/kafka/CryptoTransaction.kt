package com.distasilucas.cryptobalancetracker.model.external.kafka

import com.distasilucas.cryptobalancetracker.model.TransactionType
import java.math.BigDecimal
import java.time.LocalDateTime

data class CryptoTransaction(
    val idempotencyKey: String,
    val cryptoInfo: CryptoInfo,
    val unitPrice: BigDecimal,
    val quantity: BigDecimal,
    val currency: String,
    val cryptoFee: CryptoFee?,
    val transactionType: TransactionType,
    val exchange: String,
    val orderNumber: String?,
    val date: LocalDateTime
)

data class CryptoInfo(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val ticker: String,
    val name: String,
    val image: String
)

data class CryptoFee(
    val quantity: BigDecimal,
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val feeValueInUSDT: BigDecimal
)
