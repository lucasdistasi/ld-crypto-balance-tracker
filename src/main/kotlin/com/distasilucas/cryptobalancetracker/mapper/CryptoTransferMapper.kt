package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.model.command.CryptoReference
import com.distasilucas.cryptobalancetracker.model.command.TransferCryptoCommand
import com.distasilucas.cryptobalancetracker.model.command.TransferFeeCommand
import com.distasilucas.cryptobalancetracker.model.request.AssetRequest
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransferRequest
import com.distasilucas.cryptobalancetracker.model.request.TransferFeeRequest

fun CryptoTransferRequest.toCommand(idempotencyKey: String) = TransferCryptoCommand.create(
    idempotencyKey = idempotencyKey,
    holdingId = holdingId,
    targetPlatformId = targetPlatformId,
    quantityToTransfer = quantityToTransfer,
    sendFullQuantity = sendFullQuantity,
    fee = fee?.toCommand(),
)

private fun TransferFeeRequest.toCommand() = TransferFeeCommand.create(
    amount = amount,
    asset = asset?.toCryptoReference(),
)

private fun AssetRequest.toCryptoReference() = CryptoReference.create(
    coinGeckoId = coingeckoId,
    coinMarketCapId = coinMarketCapId,
)
