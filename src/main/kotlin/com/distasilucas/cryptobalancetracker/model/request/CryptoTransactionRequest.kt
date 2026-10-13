package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_SIZE
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.CURRENCY_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.DATE_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.DATE_PAST_OR_PRESENT
import com.distasilucas.cryptobalancetracker.constants.FEE_COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.FEE_COINGECKO_ID_SIZE
import com.distasilucas.cryptobalancetracker.constants.FEE_COIN_MARKET_CAP_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.FEE_COIN_MARKET_CAP_ID_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.FEE_QUANTITY_DIGITS
import com.distasilucas.cryptobalancetracker.constants.FEE_QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.FEE_QUANTITY_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_DIGITS
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.TRANSACTION_TYPE_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_DIGITS
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_POSITIVE
import com.distasilucas.cryptobalancetracker.model.TransactionType
import jakarta.validation.Valid
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.PastOrPresent
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

data class CryptoTransactionRequest(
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

    @field:NotNull(message = UNIT_PRICE_NOT_NULL)
    @field:Positive(message = UNIT_PRICE_POSITIVE)
    @field:Digits(integer = 10, fraction = 18, message = UNIT_PRICE_DIGITS)
    val unitPrice: BigDecimal?,

    val orderId: String? = null,

    @field:NotNull(message = DATE_NOT_NULL)
    @field:PastOrPresent(message = DATE_PAST_OR_PRESENT)
    val date: LocalDateTime?,

    @field:NotNull(message = TRANSACTION_TYPE_NOT_NULL)
    val transactionType: TransactionType?,

    @field:NotBlank(message = CURRENCY_NOT_BLANK)
    val currency: String?,

    @field:Valid
    val cryptoFee: CryptoFeeRequest
)

data class CryptoFeeRequest(
    @field:NotBlank(message = FEE_COINGECKO_ID_NOT_BLANK)
    @field:Size(max = 255, message = FEE_COINGECKO_ID_SIZE)
    val coinGeckoId: String?,

    @field:NotNull(message = FEE_COIN_MARKET_CAP_ID_NOT_NULL)
    @field:Positive(message = FEE_COIN_MARKET_CAP_ID_POSITIVE)
    val coinMarketCapId: Long?,

    @field:NotNull(message = FEE_QUANTITY_NOT_NULL)
    @field:Positive(message = FEE_QUANTITY_POSITIVE)
    @field:Digits(integer = 20, fraction = 18, message = FEE_QUANTITY_DIGITS)
    val quantity: BigDecimal?
)
