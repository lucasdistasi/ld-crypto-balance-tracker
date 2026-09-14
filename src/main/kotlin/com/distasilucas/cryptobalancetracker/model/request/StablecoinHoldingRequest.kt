package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_SIZE
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_DIGITS
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_POSITIVE
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.util.UUID

data class StablecoinHoldingRequest(
    @field:NotBlank(message = COINGECKO_ID_NOT_BLANK)
    @field:Size(max = 255, message = COINGECKO_ID_SIZE)
    val coinGeckoId: String?,

    @field:NotNull(message = COIN_MARKET_CAP_ID_NOT_NULL)
    @field:Positive(message = COIN_MARKET_CAP_ID_POSITIVE)
    val coinMarketCapId: Long?,

    @field:NotNull(message = QUANTITY_NOT_NULL)
    @field:Positive(message = QUANTITY_POSITIVE)
    @field:Digits(integer = 20, fraction = 18, message = QUANTITY_DIGITS)
    val quantity: BigDecimal?,

    @field:NotNull(message = PLATFORM_ID_NOT_NULL)
    val platformId: UUID?,
)