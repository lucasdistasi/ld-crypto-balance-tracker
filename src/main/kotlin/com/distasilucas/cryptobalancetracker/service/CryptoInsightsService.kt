package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.ALL_CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_CHANGES_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_CRYPTOS_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoPriceChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionOthersResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightUsdValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformsOthersInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformCryptosOthersInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionOthersResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionPlatformResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformBalanceInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.annotation.Cacheable
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

private const val TOP_CRYPTOS_LIMIT = 10
private const val TOP_PLATFORMS_LIMIT = 10
private const val TOP_INSIGHT_ITEMS_LIMIT = 10

private data class PricedCryptoPlatformInsight(
    val platformId: UUID,
    val platformName: String,
    val quantity: BigDecimal,
    val usdBalance: BigDecimal,
    val allocationPercentage: Double,
)

private data class PricedPlatformCrypto(
    val holding: CryptoHoldingEntity,
    val crypto: CryptoResponse,
    val usdBalance: BigDecimal,
)

private data class RankedPlatformCrypto(
    val pricedCrypto: PricedPlatformCrypto,
    val allocationPercentage: Double,
)

private data class PricedDistributionCrypto(
    val crypto: CryptoResponse,
    val usdBalance: BigDecimal,
)

private data class RankedDistributionCrypto(
    val pricedCrypto: PricedDistributionCrypto,
    val allocationPercentage: Double,
)

private data class PricedPlatformDistribution(
    val platformId: UUID,
    val platformName: String,
    val platformType: String,
    val usdBalance: BigDecimal,
)

private data class AggregatedCryptoInsight(
    val coingeckoId: String,
    val crypto: CryptoResponse?,
    val quantity: BigDecimal,
    val usdPrice: BigDecimal?,
) {
    val usdBalance: BigDecimal?
        get() = usdPrice?.multiply(quantity)
}

private data class RankedPlatformDistribution(
    val platform: PricedPlatformDistribution,
    val allocationPercentage: Double,
)

@Service
class CryptoInsightsService(
    private val cryptoHoldingRepository: CryptoHoldingRepository,
    private val cryptoService: CryptoService,
    private val platformService: PlatformService,
) {

    private val log = KotlinLogging.logger("CryptoInsightsService")

    @Cacheable(cacheNames = [TOP_CRYPTOS_CACHE], sync = true)
    fun retrieveTopCryptos(): List<TopCryptoBalanceResponse> {
        log.debug { "Retrieving top $TOP_CRYPTOS_LIMIT cryptos by USD balance" }

        val holdingsByCryptoId = positiveHoldings(cryptoHoldingRepository.findAll(), "top crypto insights")
            .groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return emptyList()
        }

        val cryptosById = cryptoService.retrieveAllByIds(holdingsByCryptoId.keys)
            .associateBy { it.coingeckoId }

        return holdingsByCryptoId.mapNotNull { (coinGeckoId, holdings) ->
            val crypto = cryptosById[coinGeckoId]
            if (crypto == null) {
                log.warn {
                    "Crypto with coingeckoId=$coinGeckoId was not found in ld-crypto-service; " +
                            "excluding it from top cryptos"
                }
                return@mapNotNull null
            }

            val price = crypto.price.toBigDecimalOrNull()
            if (price == null || price <= BigDecimal.ZERO) {
                log.warn {
                    "Invalid USD price '${crypto.price}' for coingeckoId=$coinGeckoId; " +
                            "excluding it from top cryptos"
                }
                return@mapNotNull null
            }

            val quantity = holdings.fold(BigDecimal.ZERO) { total, holding -> total + holding.holding }
            TopCryptoBalanceResponse(
                ticker = crypto.symbol,
                balance = quantity * price,
            )
        }
            .sortedWith(compareByDescending<TopCryptoBalanceResponse> { it.balance }.thenBy { it.ticker })
            .take(TOP_CRYPTOS_LIMIT)
            .map { it.copy(balance = it.balance.setScale(2, RoundingMode.HALF_UP)) }
    }

    @Cacheable(cacheNames = [ALL_CRYPTO_INSIGHTS_CACHE], sync = true)
    fun retrieveAllCryptoInsights(): AllCryptoInsightsResponse {
        log.debug { "Retrieving insights for all owned cryptos" }

        val holdingsByCryptoId = positiveHoldings(
            cryptoHoldingRepository.findAll(),
            "all crypto insights",
        ).groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return AllCryptoInsightsResponse(
                balances = CryptoInsightsBalanceResponse(BigDecimal.ZERO.toUsdString()),
                valuation = null,
                cryptos = emptyList(),
            )
        }

        val cryptosById = cryptoService.retrieveAllByIds(holdingsByCryptoId.keys)
            .associateBy(CryptoResponse::coingeckoId)

        val aggregatedCryptos = holdingsByCryptoId.map { (coingeckoId, holdings) ->
            val quantity = holdings.sumOf(CryptoHoldingEntity::holding)
            val crypto = cryptosById[coingeckoId]

            if (crypto == null) {
                log.warn {
                    "Crypto with coingeckoId=$coingeckoId was not found in ld-crypto-service; " +
                            "including it without valuation in all crypto insights"
                }
                return@map AggregatedCryptoInsight(
                    coingeckoId = coingeckoId,
                    crypto = null,
                    quantity = quantity,
                    usdPrice = null,
                )
            }

            val usdPrice = crypto.price.toBigDecimalOrNull()
                ?.takeIf { it > BigDecimal.ZERO }
            if (usdPrice == null) {
                log.warn {
                    "Invalid USD price '${crypto.price}' for coingeckoId=$coingeckoId; " +
                            "including it without valuation in all crypto insights"
                }
            }

            AggregatedCryptoInsight(
                coingeckoId = coingeckoId,
                crypto = crypto,
                quantity = quantity,
                usdPrice = usdPrice,
            )
        }

        val totalUsdBalance = aggregatedCryptos.sumOf { it.usdBalance ?: BigDecimal.ZERO }
        val unpricedCryptoCount = aggregatedCryptos.count { it.usdBalance == null }
        val orderedCryptos = aggregatedCryptos.sortedWith(
            compareBy<AggregatedCryptoInsight> { it.usdBalance == null }
                .thenByDescending { it.usdBalance ?: BigDecimal.ZERO }
                .thenBy { it.crypto?.name.orEmpty() }
                .thenBy(AggregatedCryptoInsight::coingeckoId)
        )

        return AllCryptoInsightsResponse(
            balances = CryptoInsightsBalanceResponse(totalUsdBalance.toUsdString()),
            valuation = if (unpricedCryptoCount == 0) {
                null
            } else {
                CryptoInsightsValuationResponse(
                    complete = false,
                    unpricedCryptoCount = unpricedCryptoCount,
                )
            },
            cryptos = orderedCryptos.map { aggregatedCrypto ->
                val crypto = aggregatedCrypto.crypto
                val usdBalance = aggregatedCrypto.usdBalance

                AllCryptoInsightResponse(
                    coingeckoId = aggregatedCrypto.coingeckoId,
                    name = crypto?.name,
                    symbol = crypto?.symbol,
                    image = crypto?.image,
                    quantity = aggregatedCrypto.quantity.toPlainString(),
                    price = CryptoInsightUsdValueResponse(aggregatedCrypto.usdPrice?.toPlainString()),
                    balances = CryptoInsightUsdValueResponse(usdBalance?.toUsdString()),
                    allocationPercentage = usdBalance?.let {
                        calculateAllocationPercentage(totalUsdBalance, it)
                    },
                    priceChange = crypto?.priceChange?.let {
                        AllCryptoPriceChangeResponse(
                            changePercentageIn24h = it.changePercentageIn24h,
                            changePercentageIn7d = it.changePercentageIn7d,
                            changePercentageIn30d = it.changePercentageIn30d,
                        )
                    },
                    valuationStatus = if (usdBalance == null) CryptoValuationStatus.UNAVAILABLE else null,
                )
            },
        )
    }

    @Cacheable(cacheNames = [CRYPTO_DISTRIBUTION_CACHE], sync = true)
    fun retrieveCryptoDistribution(): CryptoDistributionResponse {
        log.debug { "Retrieving full crypto portfolio distribution" }

        val holdingsByCryptoId = positiveHoldings(
            cryptoHoldingRepository.findAll(),
            "crypto distribution",
        ).groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return CryptoDistributionResponse(
                balances = CryptoDistributionBalanceResponse(BigDecimal.ZERO.toUsdString()),
                topCryptosLimit = TOP_CRYPTOS_LIMIT,
                cryptos = emptyList(),
                others = null,
            )
        }

        val cryptosById = cryptoService.retrieveAllByIds(holdingsByCryptoId.keys)
            .associateBy { it.coingeckoId }

        val pricedCryptos = holdingsByCryptoId.map { (coingeckoId, holdings) ->
            val crypto = cryptosById[coingeckoId]
                ?: run {
                    log.warn {
                        "Crypto with coingeckoId=$coingeckoId was not found in ld-crypto-service; " +
                                "cannot calculate crypto distribution"
                    }
                    throw ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Crypto with id '$coingeckoId' was not found while retrieving crypto distribution",
                    )
                }

            val price = crypto.price.toBigDecimalOrNull()
                ?.takeIf { it > BigDecimal.ZERO }
                ?: run {
                    log.warn {
                        "Invalid USD price '${crypto.price}' for coingeckoId=$coingeckoId; " +
                                "cannot calculate crypto distribution"
                    }
                    throw ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid USD price received for crypto with id '$coingeckoId'",
                    )
                }

            val quantity = holdings.sumOf(CryptoHoldingEntity::holding)
            PricedDistributionCrypto(
                crypto = crypto,
                usdBalance = quantity * price,
            )
        }
        val totalUsdBalance = pricedCryptos.sumOf(PricedDistributionCrypto::usdBalance)
        val rankedCryptos = pricedCryptos.map { pricedCrypto ->
            RankedDistributionCrypto(
                pricedCrypto = pricedCrypto,
                allocationPercentage = calculateAllocationPercentage(totalUsdBalance, pricedCrypto.usdBalance),
            )
        }.sortedWith(
            compareByDescending<RankedDistributionCrypto> { it.pricedCrypto.usdBalance }
                .thenByDescending(RankedDistributionCrypto::allocationPercentage)
                .thenBy { it.pricedCrypto.crypto.name }
                .thenBy { it.pricedCrypto.crypto.coingeckoId }
        )
        val cryptoResponses = rankedCryptos.take(TOP_CRYPTOS_LIMIT).map { rankedCrypto ->
            val pricedCrypto = rankedCrypto.pricedCrypto
            CryptoDistributionCryptoResponse(
                coingeckoId = pricedCrypto.crypto.coingeckoId,
                name = pricedCrypto.crypto.name,
                symbol = pricedCrypto.crypto.symbol,
                image = pricedCrypto.crypto.image,
                balances = CryptoDistributionBalanceResponse(pricedCrypto.usdBalance.toUsdString()),
                allocationPercentage = rankedCrypto.allocationPercentage,
            )
        }

        val remainingCryptos = rankedCryptos.drop(TOP_CRYPTOS_LIMIT)
        val others = if (remainingCryptos.isEmpty()) {
            null
        } else {
            val othersUsdBalance = remainingCryptos.sumOf { it.pricedCrypto.usdBalance }
            CryptoDistributionOthersResponse(
                name = "Others",
                balances = CryptoDistributionBalanceResponse(othersUsdBalance.toUsdString()),
                allocationPercentage = calculateAllocationPercentage(totalUsdBalance, othersUsdBalance),
                cryptoCount = remainingCryptos.size,
            )
        }

        return CryptoDistributionResponse(
            balances = CryptoDistributionBalanceResponse(totalUsdBalance.toUsdString()),
            topCryptosLimit = TOP_CRYPTOS_LIMIT,
            cryptos = cryptoResponses,
            others = others,
        )
    }

    @Cacheable(cacheNames = [PLATFORM_DISTRIBUTION_CACHE], sync = true)
    fun retrievePlatformsDistribution(): PlatformDistributionResponse {
        log.debug { "Retrieving full platform portfolio distribution" }

        val holdings = positiveHoldings(
            cryptoHoldingRepository.findAllWithPlatform(),
            "platform distribution",
        )

        if (holdings.isEmpty()) {
            return PlatformDistributionResponse(
                balances = PlatformDistributionBalanceResponse(BigDecimal.ZERO.toUsdString()),
                topPlatformsLimit = TOP_PLATFORMS_LIMIT,
                platforms = emptyList(),
                others = null,
            )
        }

        val holdingsByPlatformId = holdings.groupBy {
            it.platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted crypto holding")
        }
        val usdPricesByCryptoId = retrieveUsdPricesByCryptoId(
            coingeckoIds = holdings.mapTo(mutableSetOf(), CryptoHoldingEntity::coinGeckoId),
            context = "platform distribution",
        )

        val pricedPlatforms = holdingsByPlatformId.map { (platformId, platformHoldings) ->
            val platform = platformHoldings.first().platform
            val usdBalance = platformHoldings.sumOf { holding ->
                holding.holding * checkNotNull(usdPricesByCryptoId[holding.coinGeckoId])
            }

            PricedPlatformDistribution(
                platformId = platformId,
                platformName = platform.name,
                platformType = platform.type,
                usdBalance = usdBalance,
            )
        }
        val totalUsdBalance = pricedPlatforms.sumOf(PricedPlatformDistribution::usdBalance)
        val rankedPlatforms = rankPlatformsByBalance(pricedPlatforms, totalUsdBalance)
        val platformResponses = rankedPlatforms.take(TOP_PLATFORMS_LIMIT).map { rankedPlatform ->
            val platform = rankedPlatform.platform
            PlatformDistributionPlatformResponse(
                id = platform.platformId,
                name = platform.platformName,
                type = platform.platformType,
                balances = PlatformDistributionBalanceResponse(platform.usdBalance.toUsdString()),
                allocationPercentage = rankedPlatform.allocationPercentage,
            )
        }
        val remainingPlatforms = rankedPlatforms.drop(TOP_PLATFORMS_LIMIT)
        val others = if (remainingPlatforms.isEmpty()) {
            null
        } else {
            val othersUsdBalance = remainingPlatforms.sumOf { it.platform.usdBalance }
            PlatformDistributionOthersResponse(
                name = "Others",
                balances = PlatformDistributionBalanceResponse(othersUsdBalance.toUsdString()),
                allocationPercentage = calculateAllocationPercentage(totalUsdBalance, othersUsdBalance),
                platformCount = remainingPlatforms.size,
            )
        }

        return PlatformDistributionResponse(
            balances = PlatformDistributionBalanceResponse(totalUsdBalance.toUsdString()),
            topPlatformsLimit = TOP_PLATFORMS_LIMIT,
            platforms = platformResponses,
            others = others,
        )
    }

    @Cacheable(cacheNames = [PLATFORMS_BALANCE_INSIGHTS_CACHE], sync = true)
    fun retrievePlatformsBalanceInsights(): List<PlatformBalanceInsightResponse> {
        log.debug { "Retrieving balance insights for all platforms" }

        val platforms = platformService.getAllPlatforms()
        if (platforms.isEmpty()) {
            return emptyList()
        }

        val holdings = positiveHoldings(
            cryptoHoldingRepository.findAllWithPlatform(),
            "all-platform balance insights",
        )
        val usdPricesByCryptoId = if (holdings.isEmpty()) {
            emptyMap()
        } else {
            retrieveUsdPricesByCryptoId(
                coingeckoIds = holdings.mapTo(mutableSetOf(), CryptoHoldingEntity::coinGeckoId),
                context = "all-platform balance insights",
            )
        }
        val usdBalancesByPlatformId = holdings
            .groupBy {
                it.platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted crypto holding")
            }
            .mapValues { (_, platformHoldings) ->
                platformHoldings.sumOf { holding ->
                    holding.holding * checkNotNull(usdPricesByCryptoId[holding.coinGeckoId])
                }
            }
        val totalUsdBalance = usdBalancesByPlatformId.values.sumOf { it }
        val pricedPlatforms = platforms.map { platform ->
            val platformId = platform.id
                ?: throw IllegalStateException("Platform ID is missing for a persisted platform")
            PricedPlatformDistribution(
                platformId = platformId,
                platformName = platform.name,
                platformType = platform.type,
                usdBalance = usdBalancesByPlatformId[platformId] ?: BigDecimal.ZERO,
            )
        }
        val rankedPlatforms = rankPlatformsByBalance(pricedPlatforms, totalUsdBalance)

        return rankedPlatforms.map { rankedPlatform ->
            val platform = rankedPlatform.platform
            PlatformBalanceInsightResponse(
                id = platform.platformId,
                name = platform.platformName,
                type = platform.platformType,
                balances = PlatformInsightsBalanceResponse(platform.usdBalance.toUsdString()),
                allocationPercentage = rankedPlatform.allocationPercentage,
            )
        }
    }

    @Cacheable(cacheNames = [CRYPTO_CHANGES_CACHE], sync = true)
    fun retrieveCryptoChanges(): List<CryptoChangeResponse> {
        log.debug { "Retrieving 24-hour changes for owned cryptos" }

        val holdingsByCryptoId = positiveHoldings(cryptoHoldingRepository.findAll(), "crypto changes")
            .groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return emptyList()
        }

        val cryptosById = cryptoService.retrieveAllByIds(holdingsByCryptoId.keys)
            .associateBy { it.coingeckoId }

        return holdingsByCryptoId.keys.mapNotNull { coinGeckoId ->
            val crypto = cryptosById[coinGeckoId]
            if (crypto == null) {
                log.warn {
                    "Crypto with coingeckoId=$coinGeckoId was not found in ld-crypto-service; excluding it from crypto changes"
                }
                return@mapNotNull null
            }

            val price = crypto.price.toBigDecimalOrNull()
            if (price == null || price <= BigDecimal.ZERO) {
                log.warn {
                    "Invalid USD price '${crypto.price}' for coingeckoId=$coinGeckoId; excluding it from crypto changes"
                }
                return@mapNotNull null
            }

            CryptoChangeResponse(
                symbol = crypto.symbol,
                price = price,
                percentageChange = crypto.priceChange.changePercentageIn24h,
            )
        }.sortedWith(
            compareByDescending<CryptoChangeResponse> { it.percentageChange }.thenBy(CryptoChangeResponse::symbol)
        )
    }

    @Cacheable(cacheNames = [CRYPTO_INSIGHTS_CACHE], key = "#coingeckoCryptoId", sync = true)
    fun retrieveCryptoInsights(coingeckoCryptoId: String): CryptoInsightsResponse {
        log.debug { "Retrieving insights for crypto with coingeckoId=$coingeckoCryptoId" }

        val holdings = positiveHoldings(
            cryptoHoldingRepository.findAllByCoinGeckoId(coingeckoCryptoId),
            "crypto insights for coingeckoId=$coingeckoCryptoId",
        )

        if (holdings.isEmpty()) {
            throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "No positive holdings found for crypto with id '$coingeckoCryptoId'",
            )
        }

        val crypto = cryptoService.retrieveCryptoById(coingeckoCryptoId)
        val usdPrice = crypto.price.toBigDecimalOrNull()
            ?.takeIf { it > BigDecimal.ZERO }
            ?: run {
                log.warn { "Invalid USD price '${crypto.price}' for coingeckoId=$coingeckoCryptoId" }
                throw ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid USD price received for crypto with id '$coingeckoCryptoId'",
                )
            }

        val totalQuantity = holdings.sumOf(CryptoHoldingEntity::holding)
        val totalUsdBalance = totalQuantity * usdPrice
        val rankedPlatforms = holdings
            .groupBy {
                it.platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted crypto holding")
            }
            .map { (platformId, platformHoldings) ->
                val platform = platformHoldings.first().platform
                val quantity = platformHoldings.sumOf(CryptoHoldingEntity::holding)
                val usdBalance = quantity * usdPrice

                PricedCryptoPlatformInsight(
                    platformId = platformId,
                    platformName = platform.name,
                    quantity = quantity,
                    usdBalance = usdBalance,
                    allocationPercentage = calculateAllocationPercentage(totalUsdBalance, usdBalance),
                )
            }
            .sortedWith(
                compareByDescending(PricedCryptoPlatformInsight::usdBalance)
                    .thenByDescending(PricedCryptoPlatformInsight::allocationPercentage)
                    .thenBy(PricedCryptoPlatformInsight::platformName)
                    .thenBy(PricedCryptoPlatformInsight::platformId)
            )
        val platformInsights = rankedPlatforms.map { platform ->
            CryptoPlatformInsightResponse(
                platformId = platform.platformId,
                platformName = platform.platformName,
                quantity = platform.quantity.toPlainString(),
                balances = CryptoInsightsBalanceResponse(platform.usdBalance.toUsdString()),
                allocationPercentage = platform.allocationPercentage,
            )
        }

        val remainingPlatforms = rankedPlatforms.drop(TOP_INSIGHT_ITEMS_LIMIT)
        val others = if (remainingPlatforms.isEmpty()) {
            null
        } else {
            val othersQuantity = remainingPlatforms.sumOf(PricedCryptoPlatformInsight::quantity)
            val othersUsdBalance = remainingPlatforms.sumOf(PricedCryptoPlatformInsight::usdBalance)
            CryptoPlatformsOthersInsightResponse(
                name = "Others",
                quantity = othersQuantity.toPlainString(),
                balances = CryptoInsightsBalanceResponse(othersUsdBalance.toUsdString()),
                allocationPercentage = calculateAllocationPercentage(totalUsdBalance, othersUsdBalance),
                platformCount = remainingPlatforms.size,
            )
        }

        return CryptoInsightsResponse(
            cryptoInfo = CryptoInsightsInfoResponse(
                coingeckoId = crypto.coingeckoId,
                name = crypto.name,
                symbol = crypto.symbol,
                image = crypto.image,
                price = CryptoInsightsPriceResponse(usdPrice.toPlainString()),
            ),
            quantity = totalQuantity.toPlainString(),
            balances = CryptoInsightsBalanceResponse(totalUsdBalance.toUsdString()),
            topPlatformsLimit = TOP_INSIGHT_ITEMS_LIMIT,
            platforms = platformInsights,
            others = others,
        )
    }

    @Cacheable(cacheNames = [PLATFORM_INSIGHTS_CACHE], key = "#platformId.toString()", sync = true)
    fun retrievePlatformInsights(platformId: UUID): PlatformInsightsResponse {
        log.debug { "Retrieving insights for platform with id=$platformId" }

        val platform = platformService.getPlatformEntityByIdOrThrow(platformId)
        val holdings = positiveHoldings(
            cryptoHoldingRepository.findAllByPlatform(platform),
            "platform insights for platformId=$platformId",
        )

        if (holdings.isEmpty()) {
            return PlatformInsightsResponse(
                platformInfo = PlatformInsightsInfoResponse(
                    id = platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted platform"),
                    name = platform.name,
                    type = platform.type,
                ),
                balances = PlatformInsightsBalanceResponse(BigDecimal.ZERO.toUsdString()),
                topCryptosLimit = TOP_INSIGHT_ITEMS_LIMIT,
                cryptos = emptyList(),
                others = null,
            )
        }

        val cryptosById = cryptoService.retrieveAllByIds(holdings.mapTo(mutableSetOf()) { it.coinGeckoId })
            .associateBy { it.coingeckoId }

        val pricedCryptos = holdings.map { holding ->
            val crypto = cryptosById[holding.coinGeckoId]
                ?: run {
                    log.warn {
                        "Crypto with coingeckoId=${holding.coinGeckoId} was not found in ld-crypto-service; " +
                                "cannot calculate platform insights for platformId=$platformId"
                    }
                    throw ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Crypto with id '${holding.coinGeckoId}' was not found while retrieving platform insights",
                    )
                }

            val price = crypto.price.toBigDecimalOrNull()
                ?.takeIf { it > BigDecimal.ZERO }
                ?: run {
                    log.warn {
                        "Invalid USD price '${crypto.price}' for coingeckoId=${holding.coinGeckoId}; " +
                                "cannot calculate platform insights for platformId=$platformId"
                    }
                    throw ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid USD price received for crypto with id '${holding.coinGeckoId}'",
                    )
                }

            PricedPlatformCrypto(
                holding = holding,
                crypto = crypto,
                usdBalance = holding.holding * price,
            )
        }

        val totalUsdBalance = pricedCryptos.sumOf(PricedPlatformCrypto::usdBalance)
        val rankedCryptos = pricedCryptos
            .map { pricedCrypto ->
                RankedPlatformCrypto(
                    pricedCrypto = pricedCrypto,
                    allocationPercentage = calculateAllocationPercentage(totalUsdBalance, pricedCrypto.usdBalance),
                )
            }
            .sortedWith(
                compareByDescending<RankedPlatformCrypto> { it.pricedCrypto.usdBalance }
                    .thenByDescending(RankedPlatformCrypto::allocationPercentage)
                    .thenBy { it.pricedCrypto.crypto.name }
                    .thenBy { it.pricedCrypto.crypto.coingeckoId }
            )
        val cryptos = rankedCryptos.map { rankedCrypto ->
            val pricedCrypto = rankedCrypto.pricedCrypto
            val holding = pricedCrypto.holding
            val crypto = pricedCrypto.crypto
            PlatformCryptoInsightResponse(
                holdingId = holding.id
                    ?: throw IllegalStateException("Holding ID is missing for a persisted crypto holding"),
                coingeckoId = crypto.coingeckoId,
                name = crypto.name,
                symbol = crypto.symbol,
                image = crypto.image,
                quantity = holding.holding.toPlainString(),
                balances = PlatformInsightsBalanceResponse(pricedCrypto.usdBalance.toUsdString()),
                allocationPercentage = rankedCrypto.allocationPercentage,
            )
        }

        val remainingCryptos = rankedCryptos.drop(TOP_INSIGHT_ITEMS_LIMIT)
        val others = if (remainingCryptos.isEmpty()) {
            null
        } else {
            val othersUsdBalance = remainingCryptos.sumOf { it.pricedCrypto.usdBalance }
            PlatformCryptosOthersInsightResponse(
                name = "Others",
                balances = PlatformInsightsBalanceResponse(othersUsdBalance.toUsdString()),
                allocationPercentage = calculateAllocationPercentage(totalUsdBalance, othersUsdBalance),
                cryptoCount = remainingCryptos.size,
            )
        }

        return PlatformInsightsResponse(
            platformInfo = PlatformInsightsInfoResponse(
                id = platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted platform"),
                name = platform.name,
                type = platform.type,
            ),
            balances = PlatformInsightsBalanceResponse(totalUsdBalance.toUsdString()),
            topCryptosLimit = TOP_INSIGHT_ITEMS_LIMIT,
            cryptos = cryptos,
            others = others,
        )
    }

    private fun rankPlatformsByBalance(
        platforms: List<PricedPlatformDistribution>,
        totalUsdBalance: BigDecimal,
    ): List<RankedPlatformDistribution> =
        platforms.map { platform ->
            RankedPlatformDistribution(
                platform = platform,
                allocationPercentage = if (totalUsdBalance == BigDecimal.ZERO) {
                    0.0
                } else {
                    calculateAllocationPercentage(totalUsdBalance, platform.usdBalance)
                },
            )
        }.sortedWith(
            compareByDescending<RankedPlatformDistribution> { it.platform.usdBalance }
                .thenByDescending(RankedPlatformDistribution::allocationPercentage)
                .thenBy { it.platform.platformName }
                .thenBy { it.platform.platformId }
        )

    private fun positiveHoldings(holdings: List<CryptoHoldingEntity>, context: String): List<CryptoHoldingEntity> {
        val (positiveHoldings, ignoredHoldings) = holdings.partition { it.holding > BigDecimal.ZERO }

        ignoredHoldings.forEach { holding ->
            log.warn {
                "Ignoring non-positive holding id=${holding.id} coingeckoId=${holding.coinGeckoId} " +
                        "quantity=${holding.holding} during $context"
            }
        }

        return positiveHoldings
    }

    private fun retrieveUsdPricesByCryptoId(
        coingeckoIds: Set<String>,
        context: String,
    ): Map<String, BigDecimal> {
        val cryptosById = cryptoService.retrieveAllByIds(coingeckoIds)
            .associateBy(CryptoResponse::coingeckoId)

        return coingeckoIds.associateWith { coingeckoId ->
            val crypto = cryptosById[coingeckoId]
                ?: run {
                    log.warn {
                        "Crypto with coingeckoId=$coingeckoId was not found in ld-crypto-service; " +
                                "cannot calculate $context"
                    }
                    throw ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Crypto with id '$coingeckoId' was not found while retrieving $context",
                    )
                }

            crypto.price.toBigDecimalOrNull()
                ?.takeIf { it > BigDecimal.ZERO }
                ?: run {
                    log.warn {
                        "Invalid USD price '${crypto.price}' for coingeckoId=$coingeckoId; cannot calculate $context"
                    }
                    throw ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Invalid USD price received for crypto with id '$coingeckoId'",
                    )
                }
        }
    }

    private fun calculateAllocationPercentage(totalBalance: BigDecimal, platformBalance: BigDecimal): Double =
        platformBalance
            .multiply(BigDecimal("100"))
            .divide(totalBalance, 2, RoundingMode.HALF_UP)
            .toDouble()

    private fun BigDecimal.toUsdString(): String =
        setScale(2, RoundingMode.HALF_UP).toPlainString()
}
