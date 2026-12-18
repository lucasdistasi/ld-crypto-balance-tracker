package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

data class TransactionHoldingResponse(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
    val name: String,
    val ticker: String,
    val image: String?,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Crypto quantity held as a normalized decimal string", example = "0.5")
    val holding: BigDecimal,
)
