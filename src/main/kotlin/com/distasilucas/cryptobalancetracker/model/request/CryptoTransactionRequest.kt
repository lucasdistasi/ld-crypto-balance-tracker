package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.constants.BASE_ASSET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.BASE_QUANTITY_DIGITS
import com.distasilucas.cryptobalancetracker.constants.BASE_QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.BASE_QUANTITY_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.COIN_MARKET_CAP_ID_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_NOT_BLANK
import com.distasilucas.cryptobalancetracker.constants.COINGECKO_ID_SIZE
import com.distasilucas.cryptobalancetracker.constants.FEE_AMOUNT_DIGITS
import com.distasilucas.cryptobalancetracker.constants.FEE_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.FEE_AMOUNT_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.FEE_ASSET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.FEE_DEDUCTED_FROM_RECEIVED_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.OCCURRED_AT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.OCCURRED_AT_PAST_OR_PRESENT
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUOTE_AMOUNT_DIGITS
import com.distasilucas.cryptobalancetracker.constants.QUOTE_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUOTE_AMOUNT_POSITIVE
import com.distasilucas.cryptobalancetracker.constants.QUOTE_ASSET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.SIDE_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_DIGITS
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.UNIT_PRICE_POSITIVE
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

@Schema(description = "A CEX buy or sell transaction")
data class CryptoTransactionRequest(
    @field:NotNull(message = PLATFORM_ID_NOT_NULL)
    @field:Schema(description = "ID of the CEX platform account", example = "123e4567-e89b-12d3-a456-426614174000")
    val platformId: UUID?,

    @field:NotNull(message = SIDE_NOT_NULL)
    @field:Schema(description = "Transaction direction from the user's perspective: BUY or SELL", example = "BUY")
    val side: TransactionType?,

    @field:NotNull(message = OCCURRED_AT_NOT_NULL)
    @field:PastOrPresent(message = OCCURRED_AT_PAST_OR_PRESENT)
    @field:Schema(description = "Date and time the trade occurred", example = "2026-11-27T15:30:00")
    val occurredAt: LocalDateTime?,

    @field:NotNull(message = BASE_ASSET_NOT_NULL)
    @field:Valid
    @field:Schema(description = "The crypto being traded: bought in a BUY, sold in a SELL")
    val baseAsset: AssetRequest?,

    @field:NotNull(message = QUOTE_ASSET_NOT_NULL)
    @field:Valid
    @field:Schema(description = "The stablecoin paired with the crypto: paid in a BUY, received in a SELL")
    val quoteAsset: AssetRequest?,

    @field:NotNull(message = BASE_QUANTITY_NOT_NULL)
    @field:Positive(message = BASE_QUANTITY_POSITIVE)
    @field:Digits(integer = 20, fraction = 18, message = BASE_QUANTITY_DIGITS)
    @field:Schema(description = "Gross crypto quantity executed in the trade, before fees", example = "0.0158")
    val baseQuantity: BigDecimal?,

    @field:NotNull(message = QUOTE_AMOUNT_NOT_NULL)
    @field:Positive(message = QUOTE_AMOUNT_POSITIVE)
    @field:Digits(integer = 10, fraction = 18, message = QUOTE_AMOUNT_DIGITS)
    @field:Schema(description = "Gross stablecoin amount exchanged, before fees", example = "25.89")
    val quoteAmount: BigDecimal?,

    @field:NotNull(message = UNIT_PRICE_NOT_NULL)
    @field:Positive(message = UNIT_PRICE_POSITIVE)
    @field:Digits(integer = 20, fraction = 18, message = UNIT_PRICE_DIGITS)
    @field:Schema(
        description = "Price per one unit of baseAsset expressed in quoteAsset, as reported by the exchange",
        example = "1639",
    )
    val unitPrice: BigDecimal?,

    @field:Valid
    @field:Schema(description = "Fee details, or absent/null if there was no fee")
    val fee: FeeRequest? = null,
)

@Schema(description = "CoinGecko and CoinMarketCap IDs for an asset")
data class AssetRequest(
    @field:NotBlank(message = COINGECKO_ID_NOT_BLANK)
    @field:Size(max = 255, message = COINGECKO_ID_SIZE)
    @field:Schema(description = "The asset's CoinGecko ID", example = "ethereum")
    val coingeckoId: String?,

    @field:NotNull(message = COIN_MARKET_CAP_ID_NOT_NULL)
    @field:Positive(message = COIN_MARKET_CAP_ID_POSITIVE)
    @field:Schema(description = "The asset's CoinMarketCap ID", example = "1027")
    val coinMarketCapId: Long?,
)

@Schema(description = "Fee charged on the transaction")
data class FeeRequest(
    @field:NotNull(message = FEE_AMOUNT_NOT_NULL)
    @field:Positive(message = FEE_AMOUNT_POSITIVE)
    @field:Digits(integer = 20, fraction = 18, message = FEE_AMOUNT_DIGITS)
    @field:Schema(description = "Fee amount expressed in the currency of fee.asset", example = "0.0000158")
    val amount: BigDecimal?,

    @field:NotNull(message = FEE_ASSET_NOT_NULL)
    @field:Valid
    @field:Schema(description = "The asset in which the fee was charged")
    val asset: AssetRequest?,

    @field:NotNull(message = FEE_DEDUCTED_FROM_RECEIVED_AMOUNT_NOT_NULL)
    @field:Schema(
        description = "Whether the fee was withheld from the amount this trade receives",
        example = "true",
    )
    val deductedFromReceivedAmount: Boolean?,
)
