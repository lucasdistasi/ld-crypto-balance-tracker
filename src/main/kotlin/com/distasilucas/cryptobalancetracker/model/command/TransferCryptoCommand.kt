package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.constants.FEE_AMOUNT_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.FEE_ASSET_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.HOLDING_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.QUANTITY_TO_TRANSFER_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.SEND_FULL_QUANTITY_NOT_NULL
import com.distasilucas.cryptobalancetracker.constants.TARGET_PLATFORM_ID_NOT_NULL
import com.distasilucas.cryptobalancetracker.validation.crypto.CryptoInputRules
import java.math.BigDecimal
import java.util.UUID

data class TransferCryptoCommand(
    val idempotencyKey: String,
    val holdingId: UUID,
    val targetPlatformId: UUID,
    val quantityToTransfer: BigDecimal,
    val sendFullQuantity: Boolean,
    val fee: TransferFeeCommand?,
) {
    init {
        val violations = CryptoInputRules.transferCommandViolations(
            idempotencyKey = idempotencyKey,
            quantityToTransfer = quantityToTransfer,
        )
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(
            idempotencyKey: String,
            holdingId: UUID?,
            targetPlatformId: UUID?,
            quantityToTransfer: BigDecimal?,
            sendFullQuantity: Boolean?,
            fee: TransferFeeCommand?,
        ) = TransferCryptoCommand(
            idempotencyKey = idempotencyKey,
            holdingId = requireNotNull(holdingId) { HOLDING_ID_NOT_NULL },
            targetPlatformId = requireNotNull(targetPlatformId) { TARGET_PLATFORM_ID_NOT_NULL },
            quantityToTransfer = requireNotNull(quantityToTransfer) { QUANTITY_TO_TRANSFER_NOT_NULL },
            sendFullQuantity = requireNotNull(sendFullQuantity) { SEND_FULL_QUANTITY_NOT_NULL },
            fee = fee,
        )
    }
}

data class TransferFeeCommand(
    val amount: BigDecimal,
    val asset: CryptoReference,
) {
    init {
        val violations = CryptoInputRules.transferFeeViolations(
            amount = amount,
            assetPresent = true,
        )
        require(violations.isEmpty()) { violations.first() }
    }

    companion object {
        fun create(amount: BigDecimal?, asset: CryptoReference?) = TransferFeeCommand(
            amount = requireNotNull(amount) { FEE_AMOUNT_NOT_NULL },
            asset = requireNotNull(asset) { FEE_ASSET_NOT_NULL },
        )
    }
}
