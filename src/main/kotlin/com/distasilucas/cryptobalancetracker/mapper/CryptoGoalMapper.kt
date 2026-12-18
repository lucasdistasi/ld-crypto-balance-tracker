package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.model.CryptoGoal
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus

fun CreateCryptoGoalRequest.toCommand() = CreateCryptoGoalCommand.create(
    coinGeckoId = coinGeckoId,
    coinMarketCapId = coinMarketCapId,
    targetQuantity = targetQuantity,
)

fun UpdateCryptoGoalRequest.toCommand() = UpdateCryptoGoalCommand.create(targetQuantity)

fun CryptoGoal.toResponse() = CryptoGoalResponse(
    id = requireNotNull(id) { "Persisted crypto goal must have an ID" },
    crypto = CryptoGoalCryptoResponse(
        coinGeckoId = crypto.coinGeckoId,
        coinMarketCapId = crypto.coinMarketCapId,
        name = crypto.name,
        symbol = crypto.symbol,
        image = crypto.image,
        valuationStatus = if (usdPriceAvailable) null else CryptoValuationStatus.UNAVAILABLE,
    ),
    targetQuantity = targetQuantity,
    currentQuantity = currentQuantity,
    completionPercentage = completionPercentage,
    remainingQuantity = remainingQuantity,
    remainingValue = CryptoGoalValueResponse(remainingValueUsd)
)
