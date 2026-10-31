package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_SIZE
import com.distasilucas.cryptobalancetracker.constants.DATE_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.DATE_PAST_OR_PRESENT
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_DIGITS
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.STABLECOIN_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.TOTAL_AMOUNT_DIGITS
import com.distasilucas.cryptobalancetracker.constants.TOTAL_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.TOTAL_AMOUNT_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.TRANSACTION_TYPE_NOT_NULL
import com.distasilucas.cryptobalancetracker.model.TransactionType
import io.swagger.v3.oas.annotations.media.Schema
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

@Schema(
    description = "A CEX buy or sell. Quantity and totalAmount are the unadjusted values shown by the exchange."
)
data class CryptoTransactionRequest(
    @field:NotBlank(message = COINGECKO_ID_NOT_BLANK)
    @field:Size(max = 255, message = COINGECKO_ID_SIZE)
    @field:Schema(description = "CoinGecko ID of the crypto traded", example = "bitcoin")
    val coinGeckoId: String?,

    @field:NotNull(message = COIN_MARKET_CAP_ID_NOT_NULL)
    @field:Positive(message = COIN_MARKET_CAP_ID_POSITIVE)
    @field:Schema(description = "CoinMarketCap ID of the crypto traded", example = "1")
    val coinMarketCapId: Long?,

    @field:NotNull(message = QUANTITY_NOT_NULL)
    @field:Positive(message = QUANTITY_POSITIVE)
    @field:Digits(integer = 20, fraction = 18, message = QUANTITY_DIGITS)
    @field:Schema(description = "Crypto quantity received in a BUY or sold in a SELL", example = "3")
    val quantity: BigDecimal?,

    @field:NotNull(message = PLATFORM_ID_NOT_NULL)
    @field:Schema(description = "ID of the CEX platform", example = "123e4567-e89b-12d3-a456-426614174000")
    val platformId: UUID?,

    @field:NotNull(message = TOTAL_AMOUNT_NOT_NULL)
    @field:Positive(message = TOTAL_AMOUNT_POSITIVE)
    @field:Digits(integer = 10, fraction = 18, message = TOTAL_AMOUNT_DIGITS)
    @field:Schema(
        description = "Stablecoin amount paid in a BUY or obtained in a SELL, without fee adjustments",
        example = "1",
    )
    val totalAmount: BigDecimal?,

    @field:Schema(description = "Exchange order ID", example = "ORDER-123")
    val orderId: String? = null,

    @field:NotNull(message = DATE_NOT_NULL)
    @field:PastOrPresent(message = DATE_PAST_OR_PRESENT)
    @field:Schema(description = "Transaction date and time", example = "2026-10-14T12:00:00")
    val date: LocalDateTime?,

    @field:NotNull(message = TRANSACTION_TYPE_NOT_NULL)
    @field:Schema(description = "Whether the transaction is a BUY or SELL", example = "BUY")
    val transactionType: TransactionType?,

    @field:NotNull(message = STABLECOIN_NOT_NULL)
    @field:Valid
    @field:Schema(
        description = "Stablecoin paid in a BUY or obtained in a SELL",
    )
    val stablecoin: StablecoinRequest?,
)

@Schema(
    description = "CoinGecko and CoinMarketCap IDs for the stablecoin involved in the trade"
)
data class StablecoinRequest(
    @field:NotBlank(message = COINGECKO_ID_NOT_BLANK)
    @field:Size(max = 255, message = COINGECKO_ID_SIZE)
    @field:Schema(description = "CoinGecko ID of the stablecoin", example = "tether")
    val coinGeckoId: String?,

    @field:NotNull(message = COIN_MARKET_CAP_ID_NOT_NULL)
    @field:Positive(message = COIN_MARKET_CAP_ID_POSITIVE)
    @field:Schema(description = "CoinMarketCap ID of the stablecoin", example = "825")
    val coinMarketCapId: Long?,
)
