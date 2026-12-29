package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.ASSET_ALLOCATION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_HEADER
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.command.TransferCryptoCommand
import com.distasilucas.cryptobalancetracker.model.command.TransferFeeCommand
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoTransactionIdempotencyRepository
import com.distasilucas.cryptobalancetracker.repository.TransferSourceReference
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.CacheManager
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionSynchronization
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets.UTF_8
import java.security.MessageDigest
import java.util.*

private data class AssetKey(
    val coinGeckoId: String,
    val coinMarketCapId: Long,
)

private data class HoldingKey(
    val platformId: UUID,
    val asset: AssetKey,
)

private data class TransferQuantities(
    val sourceAssetDebit: BigDecimal,
    val destinationCredit: BigDecimal,
)

private data class FeeDebit(
    val holding: CryptoHoldingEntity,
    val amount: BigDecimal,
)

@Service
class CryptoTransferTransactionService(
    private val platformService: PlatformService,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
    private val idempotencyRepository: CryptoTransactionIdempotencyRepository,
    private val cacheManager: CacheManager,
) {

    private val log = KotlinLogging.logger("CryptoTransferTransactionService")

    @Transactional
    fun transfer(
        command: TransferCryptoCommand,
        sourceReference: TransferSourceReference,
        sourcePlatform: PlatformEntity,
    ) {
        if (isIdempotentRetry(command)) return

        val sourcePlatformId = sourceReference.platformId

        if (sourcePlatformId == command.targetPlatformId) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Source and target platforms must be different")
        }

        val sourceAsset = AssetKey(sourceReference.coinGeckoId, sourceReference.coinMarketCapId)
        val fee = command.fee

        // Lock the destination platform to serialize transfers with platform deletion.
        val targetPlatform = platformService.getPlatformEntityForUpdateOrThrow(command.targetPlatformId)
        val targetAssetKey = HoldingKey(command.targetPlatformId, sourceAsset)
        val sourceAssetKey = HoldingKey(sourcePlatformId, sourceAsset)
        val feeAssetKey = fee?.let {
            HoldingKey(sourcePlatformId, AssetKey(it.asset.coinGeckoId, it.asset.coinMarketCapId))
        }

        // Acquire existing holding locks in a stable order to reduce deadlocks between transfers.
        val lockedHoldings = lockExistingHoldingsInStableOrder(sourceAssetKey, feeAssetKey, targetAssetKey)

        val sourceHolding = lockedHoldings[sourceAssetKey]
            ?.takeIf { it.id == command.holdingId }
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Holding with id ${command.holdingId} not found")

        val feeIsTransferAsset = isFeePaidInTransferAsset(fee, sourceAsset)
        val quantities = calculateTransferQuantities(command, fee, feeIsTransferAsset)

        ensureSufficientBalance(sourceHolding, quantities.sourceAssetDebit, sourcePlatform.name)

        val separateFeeDebit = resolveSeparateFeeDebit(
            fee = fee,
            feeIsTransferAsset = feeIsTransferAsset,
            sourcePlatformId = sourcePlatformId,
            sourcePlatformName = sourcePlatform.name,
            lockedHoldings = lockedHoldings,
        )

        val destinationHolding = lockedHoldings[targetAssetKey]
        val sourceRemaining = sourceHolding.holding.subtract(quantities.sourceAssetDebit)
        updateOrDeleteHolding(sourceHolding, sourceRemaining)

        separateFeeDebit?.let { debit ->
            val feeRemaining = debit.holding.holding.subtract(debit.amount)
            updateOrDeleteHolding(debit.holding, feeRemaining)
        }

        if (destinationHolding == null) {
            cryptoHoldingRepository.upsertHolding(
                UUID.randomUUID(),
                sourceAsset.coinGeckoId,
                sourceAsset.coinMarketCapId,
                quantities.destinationCredit,
                command.targetPlatformId,
            )
        } else {
            destinationHolding.holding = destinationHolding.holding.add(quantities.destinationCredit)
        }

        evictPlatformHoldingsAfterCommit(sourcePlatformId, command.targetPlatformId)

        log.info {
            "Transferred ${quantities.destinationCredit} ${sourceAsset.coinGeckoId} from platform ${sourcePlatform.name} to ${targetPlatform.name}"
        }
    }

    fun isCompletedRetry(command: TransferCryptoCommand): Boolean {
        val fingerprint = requestFingerprint(command)
        val existing = idempotencyRepository.findById(command.idempotencyKey).orElse(null) ?: return false
        validateFingerprint(existing.requestFingerprint, fingerprint)
        return true
    }

    private fun isIdempotentRetry(command: TransferCryptoCommand): Boolean {
        val fingerprint = requestFingerprint(command)
        val inserted = idempotencyRepository.insertIfAbsent(command.idempotencyKey, fingerprint)
        if (inserted != 0) return false

        val existing = idempotencyRepository.findById(command.idempotencyKey).orElseThrow {
            ResponseStatusException(HttpStatus.CONFLICT, "$IDEMPOTENCY_KEY_HEADER is already being processed")
        }

        validateFingerprint(existing.requestFingerprint, fingerprint)

        return true
    }

    private fun lockExistingHoldingsInStableOrder(vararg keys: HoldingKey?): Map<HoldingKey, CryptoHoldingEntity> {
        return keys.filterNotNull()
            .distinct()
            .sortedWith(compareBy({ it.platformId.toString() }, { it.asset.coinGeckoId }, { it.asset.coinMarketCapId }))
            .mapNotNull { holdingKey ->
                cryptoHoldingRepository.findHoldingForUpdate(
                    holdingKey.asset.coinGeckoId,
                    holdingKey.asset.coinMarketCapId,
                    holdingKey.platformId,
                )?.let { holdingKey to it }
            }
            .toMap()
    }

    private fun isFeePaidInTransferAsset(fee: TransferFeeCommand?, sourceAsset: AssetKey) = fee?.let {
        it.asset.coinGeckoId == sourceAsset.coinGeckoId && it.asset.coinMarketCapId == sourceAsset.coinMarketCapId
    } == true

    private fun calculateTransferQuantities(
        command: TransferCryptoCommand,
        fee: TransferFeeCommand?,
        feeIsTransferAsset: Boolean,
    ): TransferQuantities {
        val quantity = command.quantityToTransfer

        if (fee == null || !feeIsTransferAsset) {
            return TransferQuantities(sourceAssetDebit = quantity, destinationCredit = quantity)
        }

        return if (command.sendFullQuantity) {
            TransferQuantities(sourceAssetDebit = quantity.add(fee.amount), destinationCredit = quantity)
        } else {
            val destinationCredit = quantity.subtract(fee.amount)
            if (destinationCredit <= BigDecimal.ZERO) {
                throw ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Quantity to transfer must be greater than the fee amount when fee is paid in the transferred asset",
                )
            }
            TransferQuantities(sourceAssetDebit = quantity, destinationCredit = destinationCredit)
        }
    }

    private fun ensureSufficientBalance(
        holding: CryptoHoldingEntity,
        requiredAmount: BigDecimal,
        platformName: String,
    ) {
        if (holding.holding < requiredAmount) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Insufficient balance for crypto '${holding.coinGeckoId}' on platform '$platformName'",
            )
        }
    }

    private fun resolveSeparateFeeDebit(
        fee: TransferFeeCommand?,
        feeIsTransferAsset: Boolean,
        sourcePlatformId: UUID,
        sourcePlatformName: String,
        lockedHoldings: Map<HoldingKey, CryptoHoldingEntity>,
    ): FeeDebit? {
        val separateFee = fee?.takeIf { !feeIsTransferAsset } ?: return null
        val feeHoldingKey = HoldingKey(
            sourcePlatformId,
            AssetKey(separateFee.asset.coinGeckoId, separateFee.asset.coinMarketCapId),
        )
        val feeHolding = lockedHoldings[feeHoldingKey]
            ?: throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "No balance for fee crypto '${separateFee.asset.coinGeckoId}' on platform '$sourcePlatformName'",
            )

        ensureSufficientBalance(feeHolding, separateFee.amount, sourcePlatformName)
        return FeeDebit(feeHolding, separateFee.amount)
    }

    private fun updateOrDeleteHolding(holding: CryptoHoldingEntity, remaining: BigDecimal) {
        if (remaining.signum() == 0) {
            cryptoHoldingRepository.delete(holding)
        } else {
            holding.holding = remaining
        }
    }

    private fun evictPlatformHoldingsAfterCommit(vararg platformIds: UUID) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return

        TransactionSynchronizationManager.registerSynchronization(
            object : TransactionSynchronization {
                override fun afterCommit() {
                    val holdingsCache = cacheManager.getCache(CRYPTO_TRANSACTION_HOLDINGS_CACHE)
                    platformIds.distinct().forEach { platformId -> holdingsCache?.evict(platformId.toString()) }
                    cacheManager.getCache(ASSET_ALLOCATION_CACHE)?.clear()
                }
            }
        )
    }

    private fun requestFingerprint(command: TransferCryptoCommand): String {
        val digest = MessageDigest.getInstance("SHA-256")
        listOf(
            "CRYPTO_TRANSFER",
            command.holdingId.toString(),
            command.targetPlatformId.toString(),
            command.quantityToTransfer.stripTrailingZeros().toPlainString(),
            command.sendFullQuantity.toString(),
            command.fee?.amount?.stripTrailingZeros()?.toPlainString(),
            command.fee?.asset?.coinGeckoId,
            command.fee?.asset?.coinMarketCapId?.toString(),
        ).forEach { value ->
            if (value == null) {
                digest.update(0.toByte())
            } else {
                val bytes = value.toByteArray(UTF_8)
                digest.update(1.toByte())
                digest.update(ByteBuffer.allocate(Int.SIZE_BYTES).putInt(bytes.size).array())
                digest.update(bytes)
            }
        }

        return HexFormat.of().formatHex(digest.digest())
    }

    private fun validateFingerprint(existingFingerprint: String, requestFingerprint: String) {
        if (existingFingerprint != requestFingerprint) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "$IDEMPOTENCY_KEY_HEADER was already used for a different transfer",
            )
        }
    }
}
