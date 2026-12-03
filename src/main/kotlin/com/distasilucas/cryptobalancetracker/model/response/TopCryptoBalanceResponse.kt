package com.distasilucas.cryptobalancetracker.model.response

import java.math.BigDecimal

data class TopCryptoBalanceResponse(
    val ticker: String,
    val balance: BigDecimal,
)
