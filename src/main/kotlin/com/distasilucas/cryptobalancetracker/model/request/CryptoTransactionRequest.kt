package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.model.TransactionType
import com.distasilucas.cryptobalancetracker.validation.crypto.ValidCryptoReferenceRequest
import com.distasilucas.cryptobalancetracker.validation.crypto.ValidCryptoTransactionRequest
import com.distasilucas.cryptobalancetracker.validation.crypto.ValidFeeRequest
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

@ValidCryptoTransactionRequest
@Schema(description = "A CEX buy or sell transaction")
data class CryptoTransactionRequest(
    @field:Schema(
        description = "ID of the CEX platform account",
        example = "123e4567-e89b-12d3-a456-426614174000",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val platformId: UUID?,

    @field:Schema(
        description = "Transaction direction from the user's perspective: BUY or SELL",
        example = "BUY",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val side: TransactionType?,

    @field:Schema(
        description = "Date and time the trade occurred",
        example = "2026-11-27T15:30:00",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val occurredAt: LocalDateTime?,

    @field:Valid
    @field:Schema(
        description = "The crypto being traded: bought in a BUY, sold in a SELL",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val baseAsset: AssetRequest?,

    @field:Valid
    @field:Schema(
        description = "The stablecoin paired with the crypto: paid in a BUY, received in a SELL",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val quoteAsset: AssetRequest?,

    @field:Schema(
        description = "Gross crypto quantity executed in the trade, before fees",
        example = "0.0158",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val baseQuantity: BigDecimal?,

    @field:Schema(
        description = "Gross stablecoin amount exchanged, before fees",
        example = "25.89",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val quoteAmount: BigDecimal?,

    @field:Schema(
        description = "Price per one unit of baseAsset expressed in quoteAsset, as reported by the exchange",
        example = "1639",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val unitPrice: BigDecimal?,

    @field:Valid
    @field:Schema(description = "Fee details, or absent/null if there was no fee")
    val fee: FeeRequest? = null,
)

@ValidCryptoReferenceRequest
@Schema(description = "CoinGecko and CoinMarketCap IDs for an asset")
data class AssetRequest(
    @field:Schema(
        description = "The asset's CoinGecko ID",
        example = "ethereum",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val coingeckoId: String?,

    @field:Schema(
        description = "The asset's CoinMarketCap ID",
        example = "1027",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val coinMarketCapId: Long?,
)

@ValidFeeRequest
@Schema(description = "Fee charged on the transaction")
data class FeeRequest(
    @field:Schema(
        description = "Fee amount expressed in the currency of fee.asset",
        example = "0.0000158",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val amount: BigDecimal?,

    @field:Valid
    @field:Schema(
        description = "The asset in which the fee was charged",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val asset: AssetRequest?,

    @field:Schema(
        description = "Whether the fee was withheld from the amount this trade receives",
        example = "true",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    val deductedFromReceivedAmount: Boolean?,
)
