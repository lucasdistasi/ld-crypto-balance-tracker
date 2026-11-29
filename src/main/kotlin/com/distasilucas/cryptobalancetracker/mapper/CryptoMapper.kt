package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.command.RecordCryptoTransactionCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoFee
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoInfo
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoTransaction

fun RecordCryptoTransactionCommand.toCryptoTransaction(
    cryptoResponse: CryptoResponse,
    platform: PlatformEntity,
): CryptoTransaction {
    val cryptoInfo = CryptoInfo(
        coinGeckoId = crypto.coinGeckoId,
        coinMarketCapId = crypto.coinMarketCapId,
        ticker = cryptoResponse.symbol,
        name = cryptoResponse.name,
        image = cryptoResponse.image ?: "",
    )

    return CryptoTransaction(
        idempotencyKey = idempotencyKey,
        cryptoInfo = cryptoInfo,
        unitPrice = unitPrice,
        quantity = baseQuantity,
        currency = stablecoin.coinGeckoId,
        cryptoFee = fee?.let {
            CryptoFee(
                quantity = it.amount,
                coinGeckoId = it.asset.coinGeckoId,
                coinMarketCapId = it.asset.coinMarketCapId,
            )
        },
        transactionType = side,
        exchange = platform.name,
        date = occurredAt,
    )
}
