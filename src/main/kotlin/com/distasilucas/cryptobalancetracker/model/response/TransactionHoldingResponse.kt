package com.distasilucas.cryptobalancetracker.model.response

import java.math.BigDecimal

data class TransactionHoldingResponse(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val name: String,
    val ticker: String,
    val image: String?,
    val holding: BigDecimal,
)
