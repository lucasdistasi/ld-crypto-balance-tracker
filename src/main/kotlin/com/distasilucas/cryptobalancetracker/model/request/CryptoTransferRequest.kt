package com.distasilucas.cryptobalancetracker.model.request

import com.distasilucas.cryptobalancetracker.validation.crypto.ValidCryptoTransferRequest
import com.distasilucas.cryptobalancetracker.validation.crypto.ValidTransferFeeRequest
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import java.math.BigDecimal
import java.util.UUID

@ValidCryptoTransferRequest
@Schema(description = "Transfer a crypto holding between platforms")
data class CryptoTransferRequest(
    @field:Schema(description = "ID of the source holding", requiredMode = Schema.RequiredMode.REQUIRED)
    val holdingId: UUID?,

    @field:Schema(description = "ID of the destination platform", requiredMode = Schema.RequiredMode.REQUIRED)
    val targetPlatformId: UUID?,

    @field:Schema(
        description = "Quantity to transfer, interpreted together with sendFullQuantity and fee",
        example = "1.25",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val quantityToTransfer: BigDecimal?,

    @field:Schema(
        description = "When fee is in the transferred asset, whether the destination receives the full quantity",
        example = "false",
        defaultValue = "false",
    )
    val sendFullQuantity: Boolean? = false,

    @field:Valid
    @field:Schema(description = "Optional fee charged by the source platform")
    val fee: TransferFeeRequest? = null,
)

@ValidTransferFeeRequest
@Schema(description = "Fee amount and asset")
data class TransferFeeRequest(
    @field:Schema(
        description = "Fee amount expressed in the currency of asset",
        example = "0.01",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val amount: BigDecimal?,

    @field:Valid
    @field:Schema(
        description = "Asset used to pay the fee",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val asset: AssetRequest?,
)
