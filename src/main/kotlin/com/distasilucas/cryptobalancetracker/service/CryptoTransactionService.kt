package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.config.KafkaTopicsProperties
import com.distasilucas.cryptobalancetracker.constants.ALL_CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.ASSET_ALLOCATION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_CHANGES_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.INSIGHTS_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_CREATED_TYPE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_HEADER
import com.distasilucas.cryptobalancetracker.constants.TOP_CRYPTOS_CACHE
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.mapper.toCryptoTransaction
import com.distasilucas.cryptobalancetracker.model.TransactionType
import com.distasilucas.cryptobalancetracker.model.command.RecordCryptoTransactionCommand
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoTransactionIdempotencyRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Caching
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets.UTF_8
import java.security.MessageDigest
import java.util.HexFormat
import java.util.UUID

@Service
class CryptoTransactionService(
    private val platformService: PlatformService,
    private val cryptoService: CryptoService,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
    private val cryptoTransactionIdempotencyRepository: CryptoTransactionIdempotencyRepository,
    private val outboxPublisherService: OutboxPublisherService,
    private val kafkaTopicsProperties: KafkaTopicsProperties,
) {

    private val log = KotlinLogging.logger("CryptoTransactionService")

    @Caching(
        evict = [
            CacheEvict(cacheNames = [CRYPTO_TRANSACTION_HOLDINGS_CACHE], key = "#command.platformId.toString()"),
            CacheEvict(cacheNames = [CRYPTO_INSIGHTS_CACHE], allEntries = true),
            CacheEvict(cacheNames = [ALL_CRYPTO_INSIGHTS_CACHE], allEntries = true),
            CacheEvict(cacheNames = [ASSET_ALLOCATION_CACHE], allEntries = true),
            CacheEvict(cacheNames = [PLATFORM_INSIGHTS_CACHE], key = "#command.platformId.toString()"),
            CacheEvict(cacheNames = [TOP_CRYPTOS_CACHE], allEntries = true),
            CacheEvict(cacheNames = [CRYPTO_DISTRIBUTION_CACHE], allEntries = true),
            CacheEvict(cacheNames = [PLATFORM_DISTRIBUTION_CACHE], allEntries = true),
            CacheEvict(cacheNames = [PLATFORMS_BALANCE_INSIGHTS_CACHE], allEntries = true),
            CacheEvict(cacheNames = [CRYPTO_CHANGES_CACHE], allEntries = true),
            CacheEvict(cacheNames = [INSIGHTS_SUMMARY_CACHE], allEntries = true),
        ],
    )
    @Transactional
    fun makeCEXTransaction(command: RecordCryptoTransactionCommand) {
        if (isIdempotentRetry(command)) return

        val platform = platformService.getCEXPlatformOrThrow(command.platformId)
        val coinGeckoId = command.crypto.coinGeckoId
        val coinMarketCapId = command.crypto.coinMarketCapId
        val stablecoinCoinGeckoId = command.stablecoin.coinGeckoId
        val stablecoinCoinMarketCapId = command.stablecoin.coinMarketCapId
        val side = command.side
        val baseQuantity = command.baseQuantity
        val quoteAmount = command.quoteAmount
        val fee = command.fee

        // Validate and retrieve all crypto metadata before changing holdings.
        val stablecoin = cryptoService.retrieveCryptoByIds(stablecoinCoinGeckoId, stablecoinCoinMarketCapId)
        if (!stablecoin.stablecoin) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Crypto with id '$stablecoinCoinGeckoId' is not a stablecoin",
            )
        }

        val crypto = cryptoService.retrieveCryptoByIds(coinGeckoId, coinMarketCapId)
        if (crypto.stablecoin) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Crypto with id '$coinGeckoId' is a stablecoin")
        }

        validateFeeAsset(command)

        // TODO - maybe create a single endpoint to add both (or a list of cryptos)
        // Perhaps I can also call this asynchronously
        cryptoService.saveCrypto(coinGeckoId, coinMarketCapId)
        cryptoService.saveCrypto(stablecoinCoinGeckoId, stablecoinCoinMarketCapId)

        when (side) {
            TransactionType.BUY -> {
                val cryptoReceived = if (fee != null && fee.deductedFromReceivedAmount)
                    baseQuantity - fee.amount
                else
                    baseQuantity
                changeHolding(
                    stablecoinCoinGeckoId,
                    stablecoinCoinMarketCapId,
                    quoteAmount.negate(),
                    platform,
                )
                changeHolding(coinGeckoId, coinMarketCapId, cryptoReceived, platform)
            }

            TransactionType.SELL -> {
                val stablecoinReceived = if (fee != null && fee.deductedFromReceivedAmount)
                    quoteAmount - fee.amount
                else
                    quoteAmount
                changeHolding(stablecoinCoinGeckoId, stablecoinCoinMarketCapId, stablecoinReceived, platform)
                changeHolding(coinGeckoId, coinMarketCapId, baseQuantity.negate(), platform)
            }
        }

        val cryptoTransaction = command.toCryptoTransaction(
            cryptoResponse = crypto,
            platform = platform,
        )
        outboxPublisherService.publishOutboxEvent(
            aggregateId = "${coinGeckoId}_${platform.name}",
            topic = kafkaTopicsProperties.saveCryptoTransaction,
            type = CRYPTO_TRANSACTION_CREATED_TYPE,
            payload = cryptoTransaction,
        )

        log.debug { "Recorded CEX $side transaction for crypto=$coinGeckoId on platform=${platform.name}" }
    }

    private fun isIdempotentRetry(command: RecordCryptoTransactionCommand): Boolean {
        val requestFingerprint = requestFingerprint(command)
        val inserted = cryptoTransactionIdempotencyRepository.insertIfAbsent(
            command.idempotencyKey,
            requestFingerprint,
        )
        if (inserted != 0) return false

        val existing = cryptoTransactionIdempotencyRepository.findById(command.idempotencyKey).orElseThrow {
            ResponseStatusException(HttpStatus.CONFLICT, "$IDEMPOTENCY_KEY_HEADER is already being processed")
        }

        if (existing.requestFingerprint != requestFingerprint) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT, "$IDEMPOTENCY_KEY_HEADER was already used for a different transaction",
            )
        }

        return true
    }

    private fun validateFeeAsset(command: RecordCryptoTransactionCommand) {
        val fee = command.fee ?: return
        if (!fee.deductedFromReceivedAmount) return

        val expectedAsset = when (command.side) {
            TransactionType.BUY -> command.crypto
            TransactionType.SELL -> command.stablecoin
        }

        if (fee.asset != expectedAsset) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Fee asset does not match the received asset for a ${command.side} transaction",
            )
        }
    }

    private fun requestFingerprint(command: RecordCryptoTransactionCommand): String {
        val digest = MessageDigest.getInstance("SHA-256")
        listOf(
            command.crypto.coinGeckoId,
            command.crypto.coinMarketCapId.toString(),
            command.baseQuantity.stripTrailingZeros().toPlainString(),
            command.platformId.toString(),
            command.quoteAmount.stripTrailingZeros().toPlainString(),
            command.unitPrice.stripTrailingZeros().toPlainString(),
            command.occurredAt.toString(),
            command.side.name,
            command.stablecoin.coinGeckoId,
            command.stablecoin.coinMarketCapId.toString(),
            command.fee?.amount?.stripTrailingZeros()?.toPlainString(),
            command.fee?.asset?.coinGeckoId,
            command.fee?.asset?.coinMarketCapId?.toString(),
            command.fee?.deductedFromReceivedAmount?.toString(),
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

    private fun changeHolding(
        coinGeckoId: String,
        coinMarketCapId: Long,
        quantityChange: BigDecimal,
        platform: PlatformEntity,
    ) {
        when {
            quantityChange > BigDecimal.ZERO -> cryptoHoldingRepository.upsertHolding(
                UUID.randomUUID(), coinGeckoId, coinMarketCapId, quantityChange, platform.id!!,
            )

            quantityChange < BigDecimal.ZERO -> {
                val quantityToRemove = quantityChange.negate()
                val cryptoHolding =
                    cryptoHoldingRepository.findHoldingForUpdate(coinGeckoId, coinMarketCapId, platform.id!!)
                        ?: throw ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "No balance for crypto '$coinGeckoId' on platform '${platform.name}'",
                        )

                if (cryptoHolding.holding < quantityToRemove) {
                    throw ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Insufficient balance for crypto '$coinGeckoId' on platform '${platform.name}'",
                    )
                }

                if (cryptoHolding.holding.compareTo(quantityToRemove) == 0) {
                    cryptoHoldingRepository.delete(cryptoHolding)
                } else {
                    // The entity is managed and remains row-locked until this transaction commits.
                    cryptoHolding.holding = cryptoHolding.holding.subtract(quantityToRemove)
                }
            }
        }
    }
}
