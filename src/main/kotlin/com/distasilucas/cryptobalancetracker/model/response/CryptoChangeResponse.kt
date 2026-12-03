package com.distasilucas.cryptobalancetracker.model.response

import java.math.BigDecimal

data class CryptoChangeResponse(
    val symbol: String,
    val price: BigDecimal,
    val percentageChange: Double,
)
