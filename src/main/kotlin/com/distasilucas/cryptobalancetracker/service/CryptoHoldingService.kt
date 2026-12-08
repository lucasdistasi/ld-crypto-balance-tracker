package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.ALL_CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_CHANGES_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.INSIGHTS_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_CRYPTOS_CACHE
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHolding
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHoldings
import com.distasilucas.cryptobalancetracker.model.StablecoinHolding
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.cache.annotation.Caching
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.UUID

@Service
class CryptoHoldingService(
    private val platformService: PlatformService,
    private val cryptoService: CryptoService,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
) {

    private val log = KotlinLogging.logger("CryptoHoldingService")

    @Caching(
        evict = [
            CacheEvict(cacheNames = [CRYPTO_TRANSACTION_HOLDINGS_CACHE], key = "#command.platformId.toString()"),
            CacheEvict(cacheNames = [CRYPTO_INSIGHTS_CACHE], allEntries = true),
            CacheEvict(cacheNames = [ALL_CRYPTO_INSIGHTS_CACHE], allEntries = true),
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
    fun upsertStablecoinHolding(command: UpsertStablecoinHoldingCommand): StablecoinHolding {
        val coinGeckoId = command.coinGeckoId
        val coinMarketCapId = command.coinMarketCapId
        val quantity = command.quantity
        val platform = platformService.getPlatformEntityByIdOrThrow(command.platformId)
        val crypto = cryptoService.retrieveCryptoByIds(coinGeckoId, coinMarketCapId)

        if (!crypto.stablecoin) {
            log.debug {
                "Crypto with coingeckoId=$coinGeckoId and coinMarketCapId=$coinMarketCapId is not a stablecoin. Rejecting upsert"
            }

            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Crypto with coingeckoId '$coinGeckoId' and coinMarketCapId '$coinMarketCapId' is not a stablecoin",
            )
        }

        cryptoHoldingRepository.setHolding(UUID.randomUUID(), coinGeckoId, coinMarketCapId, quantity, platform.id!!)
        cryptoService.saveCrypto(coinGeckoId, coinMarketCapId)

        log.debug {
            "Set stablecoin holding: coinGeckoId=$coinGeckoId coinMarketCapId=$coinMarketCapId " +
                    "platform=${platform.name} holding=$quantity"
        }

        val holding = cryptoHoldingRepository.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform(
            coinGeckoId, coinMarketCapId, platform
        )!!

        return StablecoinHolding(
            id = holding.id!!,
            coinGeckoId = holding.coinGeckoId,
            coinMarketCapId = holding.coinMarketCapId,
            holding = holding.holding,
            platformId = holding.platform.id!!,
        )
    }

    @Cacheable(
        cacheNames = [CRYPTO_TRANSACTION_HOLDINGS_CACHE],
        key = "#platformId.toString()",
        sync = true,
    )
    fun getTransactionHoldings(platformId: UUID): CryptoTransactionHoldings {
        log.debug { "Retrieving transaction holdings for platformId=$platformId" }

        val platform = platformService.getPlatformEntityByIdOrThrow(platformId)
        val holdings = cryptoHoldingRepository.findAllByPlatform(platform).filter { it.holding > BigDecimal.ZERO }

        if (holdings.isEmpty()) {
            return CryptoTransactionHoldings(emptyList(), emptyList())
        }

        val cryptosById = cryptoService.retrieveAllByIds(holdings.mapTo(mutableSetOf()) { it.coinGeckoId })
            .associateBy { it.coingeckoId }
        val sellableHoldings = mutableListOf<CryptoTransactionHolding>()
        val stablecoinHoldings = mutableListOf<CryptoTransactionHolding>()

        holdings.forEach { holding ->
            val crypto = cryptosById[holding.coinGeckoId]

            if (crypto == null) {
                log.warn {
                    "Crypto with coingeckoId=${holding.coinGeckoId} and coinMarketCapId=${holding.coinMarketCapId} " +
                            "not found in ld-crypto-service; excluding holding from platform=${platform.name}"
                }
            } else {
                val transactionHolding = CryptoTransactionHolding(
                    coinGeckoId = holding.coinGeckoId,
                    coinMarketCapId = holding.coinMarketCapId,
                    name = crypto.name,
                    ticker = crypto.symbol,
                    holding = holding.holding,
                    image = crypto.image,
                )

                if (crypto.stablecoin) {
                    stablecoinHoldings += transactionHolding
                } else {
                    sellableHoldings += transactionHolding
                }
            }
        }

        return CryptoTransactionHoldings(sellableHoldings, stablecoinHoldings)
    }
}
