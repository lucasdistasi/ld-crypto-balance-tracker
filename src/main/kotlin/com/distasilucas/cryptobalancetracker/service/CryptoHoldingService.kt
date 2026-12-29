package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.ALL_CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.ASSET_ALLOCATION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_CHANGES_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.constants.INSIGHTS_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_CRYPTOS_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.model.CryptoHoldingDetails
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHolding
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHoldings
import com.distasilucas.cryptobalancetracker.model.StablecoinHolding
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoCatalogCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoCatalogResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoGoalRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoPriceTargetRepository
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
    private val cryptoGoalRepository: CryptoGoalRepository,
    private val cryptoPriceTargetRepository: CryptoPriceTargetRepository,
) {

    private val log = KotlinLogging.logger("CryptoHoldingService")

    fun getHoldingById(holdingId: UUID): CryptoHoldingDetails {
        log.debug { "Retrieving crypto holding with id=$holdingId" }

        val holding = cryptoHoldingRepository.findByIdWithPlatform(holdingId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Holding with id $holdingId not found")

        val crypto = cryptoService.retrieveAllByIds(setOf(holding.coinGeckoId))
            .firstOrNull { it.coingeckoId == holding.coinGeckoId }
            ?: run {
                log.warn {
                    "Crypto with coingeckoId=${holding.coinGeckoId} was not found in ld-crypto-service. " +
                            "Cannot return holding with id=$holdingId"
                }
                throw ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Crypto metadata unavailable for holding ID $holdingId",
                )
            }

        return CryptoHoldingDetails(
            id = holding.id!!,
            coinGeckoId = holding.coinGeckoId,
            coinMarketCapId = holding.coinMarketCapId,
            cryptoName = crypto.name,
            cryptoTicker = crypto.symbol,
            cryptoImage = crypto.image,
            holding = holding.holding,
            platformName = holding.platform.name,
        )
    }

    fun getCryptoCatalog(
        platformId: UUID? = null,
        includeTracked: Boolean = false,
        stablecoinsOnly: Boolean = false,
    ): CryptoCatalogResponse =
        CryptoCatalogResponse(
            cryptos = retrieveHeldCryptos(
                platformId = platformId,
                includeTracked = includeTracked,
                stablecoinsOnly = stablecoinsOnly,
            ),
        )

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

    private fun retrieveHeldCryptos(
        platformId: UUID?,
        includeTracked: Boolean,
        stablecoinsOnly: Boolean,
    ): List<CryptoCatalogCryptoResponse> {
        val catalogType = if (stablecoinsOnly) "stablecoin catalog" else "crypto catalog"
        log.debug {
            "Retrieving $catalogType for platformId=$platformId " +
                    "includeTracked=$includeTracked stablecoinsOnly=$stablecoinsOnly"
        }

        validateCatalogRequest(platformId, includeTracked = includeTracked, stablecoinsOnly = stablecoinsOnly)

        val coinMarketCapIdsByCoinGeckoId = collectCoinMarketCapIds(
            platformId = platformId,
            includeTracked = includeTracked,
        )

        if (coinMarketCapIdsByCoinGeckoId.isEmpty()) {
            return emptyList()
        }

        val coinMarketCapIdByCoinGeckoId = resolveCoinMarketCapIdsByCoinGeckoId(
            coinMarketCapIdsByCoinGeckoId,
            collectionDescription = catalogType,
        )

        val cryptosByCoinGeckoId = cryptoService
            .retrieveAllByIds(coinMarketCapIdByCoinGeckoId.keys)
            .associateBy { it.coingeckoId }

        return toCryptoCatalogEntries(coinMarketCapIdByCoinGeckoId, cryptosByCoinGeckoId, stablecoinsOnly)
            .sortedWith(
                compareBy<CryptoCatalogCryptoResponse> { it.name?.lowercase() ?: it.coinGeckoId.lowercase() }
                    .thenBy(CryptoCatalogCryptoResponse::coinGeckoId)
            )
    }

    private fun validateCatalogRequest(
        platformId: UUID?,
        includeTracked: Boolean,
        stablecoinsOnly: Boolean,
    ) {
        if (platformId != null && includeTracked) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "includeTracked cannot be used together with platformId"
            )
        }

        if (includeTracked && stablecoinsOnly) {
            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "includeTracked cannot be used together with stablecoinsOnly"
            )
        }
    }

    private fun collectCoinMarketCapIds(
        platformId: UUID?,
        includeTracked: Boolean,
    ): Map<String, Set<Long>> {
        val coinMarketCapIdsByCoinGeckoId = linkedMapOf<String, MutableSet<Long>>()
        retrieveHoldings(platformId)
            .filter { it.holding > BigDecimal.ZERO }
            .groupBy(CryptoHoldingEntity::coinGeckoId)
            .forEach { [coinGeckoId, matchingHoldings] ->
                coinMarketCapIdsByCoinGeckoId.getOrPut(coinGeckoId) { mutableSetOf() }
                    .addAll(matchingHoldings.map(CryptoHoldingEntity::coinMarketCapId))
            }

        if (includeTracked) {
            addTrackedCryptos(coinMarketCapIdsByCoinGeckoId)
        }

        return coinMarketCapIdsByCoinGeckoId
    }

    private fun retrieveHoldings(platformId: UUID?): List<CryptoHoldingEntity> =
        if (platformId == null) {
            cryptoHoldingRepository.findAll()
        } else {
            val platform = platformService.getPlatformEntityByIdOrThrow(platformId)
            cryptoHoldingRepository.findAllByPlatform(platform)
        }

    private fun addTrackedCryptos(coinMarketCapIdsByCoinGeckoId: MutableMap<String, MutableSet<Long>>) {
        cryptoGoalRepository.findAll().forEach { goal ->
            coinMarketCapIdsByCoinGeckoId.getOrPut(goal.coinGeckoId) { mutableSetOf() }
                .add(goal.coinMarketCapId)
        }
        cryptoPriceTargetRepository.findAll().forEach { priceTarget ->
            coinMarketCapIdsByCoinGeckoId.getOrPut(priceTarget.coinGeckoId) { mutableSetOf() }
                .add(priceTarget.coinMarketCapId)
        }
    }

    private fun resolveCoinMarketCapIdsByCoinGeckoId(
        coinMarketCapIdsByCoinGeckoId: Map<String, Set<Long>>,
        collectionDescription: String,
    ): Map<String, Long> =
        coinMarketCapIdsByCoinGeckoId.mapValues { [coinGeckoId, coinMarketCapIds] ->
            if (coinMarketCapIds.size != 1) {
                val sortedCoinMarketCapIds = coinMarketCapIds.sorted()
                log.error {
                    "Conflicting CoinMarketCap IDs $sortedCoinMarketCapIds found for " +
                            "coingeckoId=$coinGeckoId in $collectionDescription"
                }
                throw ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Conflicting CoinMarketCap IDs for crypto with CoinGecko ID '$coinGeckoId'",
                )
            }

            coinMarketCapIds.single()
        }

    private fun toCryptoCatalogEntries(
        coinMarketCapIdByCoinGeckoId: Map<String, Long>,
        cryptosByCoinGeckoId: Map<String, CryptoResponse>,
        stablecoinsOnly: Boolean,
    ): List<CryptoCatalogCryptoResponse> =
        coinMarketCapIdByCoinGeckoId.mapNotNull { [coinGeckoId, coinMarketCapId] ->
            val crypto = cryptosByCoinGeckoId[coinGeckoId]
            if (crypto == null) {
                logMissingCryptoMetadata(coinGeckoId, stablecoinsOnly)
            }

            if (stablecoinsOnly && crypto?.stablecoin != true) {
                return@mapNotNull null
            }

            CryptoCatalogCryptoResponse(
                coinGeckoId = coinGeckoId,
                coinMarketCapId = coinMarketCapId,
                name = crypto?.name,
                ticker = crypto?.symbol,
                image = crypto?.image,
            )
        }

    private fun logMissingCryptoMetadata(coinGeckoId: String, stablecoinsOnly: Boolean) {
        log.warn {
            "Crypto with coingeckoId=$coinGeckoId was not found in ld-crypto-service; " +
                if (stablecoinsOnly) {
                    "excluding it from stablecoin catalog because its stablecoin status is unknown"
                } else {
                    "including it with unavailable metadata in crypto catalog"
                }
        }
    }
}
