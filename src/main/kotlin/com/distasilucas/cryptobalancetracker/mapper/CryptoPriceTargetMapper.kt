package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.model.CryptoPriceTarget
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetCurrentPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import java.math.BigDecimal

fun CreateCryptoPriceTargetRequest.toCommand() = CreateCryptoPriceTargetCommand.create(
    coinGeckoId = coinGeckoId,
    coinMarketCapId = coinMarketCapId,
    targetPrice = targetPrice,
)

fun UpdateCryptoPriceTargetRequest.toCommand() = UpdateCryptoPriceTargetCommand.create(targetPrice)

fun CryptoPriceTarget.toResponse() = CryptoPriceTargetResponse(
    id = requireNotNull(id) { "Persisted crypto price target must have an ID" },
    crypto = CryptoPriceTargetCryptoResponse(
        coinGeckoId = crypto.coinGeckoId,
        coinMarketCapId = crypto.coinMarketCapId,
        name = crypto.name,
        symbol = crypto.symbol,
        image = crypto.image,
        price = CryptoPriceTargetCurrentPriceResponse(currentPriceUsd?.toDecimalString()),
        valuationStatus = if (usdPriceAvailable) null else CryptoValuationStatus.UNAVAILABLE,
    ),
    targetPrice = CryptoPriceTargetValueResponse(targetPrice.toDecimalString()),
    changeToTarget = CryptoPriceTargetChangeResponse(
        usd = changeToTargetUsd?.toDecimalString(),
        percentage = changeToTargetPercentage,
    ),
)

private fun BigDecimal.toDecimalString(): String =
    stripTrailingZeros().toPlainString()
