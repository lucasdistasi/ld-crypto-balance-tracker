package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.command.CryptoReference
import com.distasilucas.cryptobalancetracker.model.command.FeeCommand
import com.distasilucas.cryptobalancetracker.model.command.RecordCryptoTransactionCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoFee
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoInfo
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoTransaction
import com.distasilucas.cryptobalancetracker.model.request.AssetRequest
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransactionRequest
import com.distasilucas.cryptobalancetracker.model.request.FeeRequest

fun CryptoTransactionRequest.toCommand(idempotencyKey: String) = RecordCryptoTransactionCommand(
    idempotencyKey = idempotencyKey,
    crypto = requireNotNull(baseAsset).toCryptoReference(),
    stablecoin = requireNotNull(quoteAsset).toCryptoReference(),
    baseQuantity = requireNotNull(baseQuantity),
    quoteAmount = requireNotNull(quoteAmount),
    unitPrice = requireNotNull(unitPrice),
    platformId = requireNotNull(platformId),
    occurredAt = requireNotNull(occurredAt),
    side = requireNotNull(side),
    fee = fee?.toFeeCommand(),
)

fun FeeRequest.toFeeCommand() = FeeCommand(
    amount = requireNotNull(amount),
    asset = requireNotNull(asset).toCryptoReference(),
    deductedFromReceivedAmount = requireNotNull(deductedFromReceivedAmount),
)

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

private fun AssetRequest.toCryptoReference() = CryptoReference(
    coinGeckoId = requireNotNull(coingeckoId),
    coinMarketCapId = requireNotNull(coinMarketCapId),
)
