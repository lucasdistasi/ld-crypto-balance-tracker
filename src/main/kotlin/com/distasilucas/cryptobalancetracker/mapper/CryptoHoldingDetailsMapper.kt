package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.model.CryptoHoldingDetails
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingDetailsResponse

fun CryptoHoldingDetails.toResponse() = CryptoHoldingDetailsResponse(
    id = id,
    coinGeckoId = coinGeckoId,
    coinMarketCapId = coinMarketCapId,
    cryptoName = cryptoName,
    cryptoTicker = cryptoTicker,
    cryptoImage = cryptoImage,
    holding = holding,
    platformName = platformName,
)
