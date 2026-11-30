package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHolding
import com.distasilucas.cryptobalancetracker.model.StablecoinHolding
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingResponse
import com.distasilucas.cryptobalancetracker.model.response.TransactionHoldingResponse

fun CryptoTransactionHolding.toTransactionHoldingResponse() = TransactionHoldingResponse(
    coinGeckoId = coinGeckoId,
    coinMarketCapId = coinMarketCapId,
    name = name,
    ticker = ticker,
    image = image,
    holding = holding,
)

fun StablecoinHoldingRequest.toCommand() = UpsertStablecoinHoldingCommand(
    coinGeckoId = requireNotNull(coinGeckoId),
    coinMarketCapId = requireNotNull(coinMarketCapId),
    quantity = requireNotNull(quantity),
    platformId = requireNotNull(platformId),
)

fun StablecoinHolding.toResponse() = CryptoHoldingResponse(
    id = id,
    coinGeckoId = coinGeckoId,
    coinMarketCapId = coinMarketCapId,
    holding = holding,
    platformId = platformId,
)
