package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.model.StablecoinHolding
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingResponse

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
