package com.distasilucas.cryptobalancetracker.model.response

import com.distasilucas.cryptobalancetracker.serialization.NormalizedBigDecimal
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

data class TopCryptoBalanceResponse(
    val ticker: String,

    @field:NormalizedBigDecimal
    @field:Schema(type = "string", description = "Current USD balance as a normalized decimal string", example = "1000")
    val balance: BigDecimal,
)
