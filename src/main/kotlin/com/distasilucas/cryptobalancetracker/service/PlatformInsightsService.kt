package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.BTC_BALANCE_SCALE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import com.distasilucas.cryptobalancetracker.model.response.PlatformBalanceInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformCryptosOthersInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionOthersResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionPlatformResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformsBalanceInsightsResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

private const val TOP_PLATFORMS_LIMIT = 10
private const val TOP_INSIGHT_ITEMS_LIMIT = 10

private data class PricedPlatformCrypto(
    val holding: CryptoHoldingEntity,
    val crypto: CryptoResponse?,
    val usdBalance: BigDecimal?,
)

private data class RankedPlatformCrypto(
    val pricedCrypto: PricedPlatformCrypto,
    val allocationPercentage: Double?,
)

private data class PricedPlatformDistribution(
    val platformId: UUID,
    val platformName: String,
    val platformType: String,
    val usdBalance: BigDecimal?,
)

private data class RankedPlatformDistribution(
    val platform: PricedPlatformDistribution,
    val allocationPercentage: Double?,
)

@Service
class PlatformInsightsService(
    private val platformService: PlatformService,
    private val cryptoInsightsSupport: CryptoInsightsSupport,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
) {

    private val log = KotlinLogging.logger("PlatformInsightsService")

    @Cacheable(cacheNames = [PLATFORM_DISTRIBUTION_CACHE], sync = true)
    fun retrievePlatformsDistribution(): PlatformDistributionResponse {
        log.debug { "Retrieving full platform portfolio distribution" }

        val holdings = cryptoInsightsSupport.positiveHoldings(
            cryptoHoldingRepository.findAllWithPlatform(),
            "platform distribution",
        )

        if (holdings.isEmpty()) {
            return PlatformDistributionResponse(
                balances = PlatformDistributionBalanceResponse(BigDecimal.ZERO),
                topPlatformsLimit = TOP_PLATFORMS_LIMIT,
                platforms = emptyList(),
                others = null,
            )
        }

        val holdingsByPlatformId = holdings.groupBy {
            it.platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted crypto holding")
        }
        val pricing = cryptoInsightsSupport.retrieveCryptoPricing(
            coingeckoIds = holdings.mapTo(mutableSetOf(), CryptoHoldingEntity::coinGeckoId),
            context = "platform distribution",
        )

        val pricedPlatforms = holdingsByPlatformId.mapNotNull { [platformId, platformHoldings] ->
            val platform = platformHoldings.first().platform
            val valuedHoldings = platformHoldings.filter { it.coinGeckoId in pricing.usdPricesByCryptoId }
            if (valuedHoldings.isEmpty()) {
                return@mapNotNull null
            }
            val usdBalance = valuedHoldings.sumOf { holding ->
                holding.holding * checkNotNull(pricing.usdPricesByCryptoId[holding.coinGeckoId])
            }

            PricedPlatformDistribution(
                platformId = platformId,
                platformName = platform.name,
                platformType = platform.type,
                usdBalance = usdBalance,
            )
        }
        val totalUsdBalance = pricedPlatforms.sumOf { it.usdBalance ?: BigDecimal.ZERO }
        val rankedPlatforms = rankPlatformsByBalance(pricedPlatforms, totalUsdBalance)
        val platformResponses = rankedPlatforms.take(TOP_PLATFORMS_LIMIT).map { rankedPlatform ->
            val platform = rankedPlatform.platform
            PlatformDistributionPlatformResponse(
                id = platform.platformId,
                name = platform.platformName,
                type = platform.platformType,
                balances = PlatformDistributionBalanceResponse(checkNotNull(platform.usdBalance)),
                allocationPercentage = checkNotNull(rankedPlatform.allocationPercentage),
            )
        }
        val remainingPlatforms = rankedPlatforms.drop(TOP_PLATFORMS_LIMIT)
        val others = if (remainingPlatforms.isEmpty()) {
            null
        } else {
            val othersUsdBalance = remainingPlatforms.sumOf { it.platform.usdBalance ?: BigDecimal.ZERO }
            PlatformDistributionOthersResponse(
                name = "Others",
                balances = PlatformDistributionBalanceResponse(othersUsdBalance),
                allocationPercentage = cryptoInsightsSupport.calculateAllocationPercentage(totalUsdBalance, othersUsdBalance),
                platformCount = remainingPlatforms.size,
            )
        }

        return PlatformDistributionResponse(
            balances = PlatformDistributionBalanceResponse(
                if (pricedPlatforms.isEmpty()) null else totalUsdBalance,
            ),
            valuation = cryptoInsightsSupport.valuationMetadata(pricing.unpricedCryptoIds.size),
            topPlatformsLimit = TOP_PLATFORMS_LIMIT,
            platforms = platformResponses,
            others = others,
        )
    }

    @Cacheable(cacheNames = [PLATFORMS_BALANCE_INSIGHTS_CACHE], sync = true)
    fun retrievePlatformsBalanceInsights(): PlatformsBalanceInsightsResponse {
        log.debug { "Retrieving balance insights for all platforms" }

        val platforms = platformService.getAllPlatforms()
        if (platforms.isEmpty()) {
            return PlatformsBalanceInsightsResponse(platforms = emptyList())
        }

        val holdings = cryptoInsightsSupport.positiveHoldings(
            cryptoHoldingRepository.findAllWithPlatform(),
            "all-platform balance insights",
        )
        val pricing = if (holdings.isEmpty()) {
            CryptoPricingResult(emptyMap(), emptyMap(), emptySet())
        } else {
            cryptoInsightsSupport.retrieveCryptoPricing(
                coingeckoIds = holdings.mapTo(mutableSetOf(), CryptoHoldingEntity::coinGeckoId),
                context = "all-platform balance insights",
            )
        }
        val holdingsByPlatformId = holdings
            .groupBy {
                it.platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted crypto holding")
            }
        val usdBalancesByPlatformId = holdingsByPlatformId.mapNotNull { [platformId, platformHoldings] ->
            val valuedHoldings = platformHoldings.filter { it.coinGeckoId in pricing.usdPricesByCryptoId }
            if (valuedHoldings.isEmpty()) {
                return@mapNotNull null
            }
            platformId to valuedHoldings.sumOf { holding ->
                holding.holding * checkNotNull(pricing.usdPricesByCryptoId[holding.coinGeckoId])
            }
        }.toMap()
        val totalUsdBalance = usdBalancesByPlatformId.values.sumOf { it }
        val pricedPlatforms = platforms.map { platform ->
            val platformId =
                platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted platform")
            val usdBalance = when (platformId) {
                !in holdingsByPlatformId -> BigDecimal.ZERO
                in usdBalancesByPlatformId -> usdBalancesByPlatformId.getValue(platformId)
                else -> null
            }
            PricedPlatformDistribution(
                platformId = platformId,
                platformName = platform.name,
                platformType = platform.type,
                usdBalance = usdBalance,
            )
        }
        val rankedPlatforms = rankPlatformsByBalance(pricedPlatforms, totalUsdBalance)

        return PlatformsBalanceInsightsResponse(
            valuation = cryptoInsightsSupport.valuationMetadata(pricing.unpricedCryptoIds.size),
            platforms = rankedPlatforms.map { rankedPlatform ->
                val platform = rankedPlatform.platform
                PlatformBalanceInsightResponse(
                    id = platform.platformId,
                    name = platform.platformName,
                    type = platform.platformType,
                    balances = PlatformInsightsBalanceResponse(platform.usdBalance),
                    allocationPercentage = rankedPlatform.allocationPercentage,
                )
            },
        )
    }

    @Cacheable(cacheNames = [PLATFORM_INSIGHTS_CACHE], key = "#platformId.toString()", sync = true)
    fun retrievePlatformInsights(platformId: UUID): PlatformInsightsResponse {
        log.debug { "Retrieving insights for platform with id=$platformId" }

        val platform = platformService.getPlatformEntityByIdOrThrow(platformId)
        val holdings = cryptoInsightsSupport.positiveHoldings(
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
                balances = PlatformInsightsTotalBalanceResponse(
                    usd = BigDecimal.ZERO,
                    btc = BigDecimal.ZERO,
                ),
                topCryptosLimit = TOP_INSIGHT_ITEMS_LIMIT,
                cryptos = emptyList(),
                others = null,
            )
        }

        val pricing = cryptoInsightsSupport.retrieveCryptoPricing(
            coingeckoIds = holdings.mapTo(mutableSetOf(), CryptoHoldingEntity::coinGeckoId),
            context = "platform insights for platformId=$platformId",
        )
        var usdBalanceTotal = BigDecimal.ZERO
        var hasValidUsdPrice = false
        var btcBalanceTotal = BigDecimal.ZERO
        var hasValidBtcPrice = false
        val missingBtcPriceIds = mutableSetOf<String>()
        val pricedCryptos = holdings.map { holding ->
            val crypto = pricing.cryptosById[holding.coinGeckoId]
            val usdPrice = pricing.usdPricesByCryptoId[holding.coinGeckoId]
            val usdBalance = usdPrice?.let { holding.holding * it }
            if (usdBalance != null) {
                usdBalanceTotal += usdBalance
                hasValidUsdPrice = true
            }

            val btcPrice = crypto?.price?.btc?.takeIf { it > BigDecimal.ZERO }
            if (btcPrice == null) {
                missingBtcPriceIds += holding.coinGeckoId
            } else {
                btcBalanceTotal += holding.holding.multiply(btcPrice)
                hasValidBtcPrice = true
            }

            PricedPlatformCrypto(
                holding = holding,
                crypto = crypto,
                usdBalance = usdBalance,
            )
        }

        val totalUsdBalance = usdBalanceTotal.takeIf { hasValidUsdPrice }
        val totalBtcBalance = btcBalanceTotal
            .takeIf { hasValidBtcPrice }
            ?.setScale(BTC_BALANCE_SCALE, RoundingMode.HALF_UP)
        if (missingBtcPriceIds.isNotEmpty()) {
            log.warn {
                val outcome = if (hasValidBtcPrice) {
                    "Including only holdings with valid BTC prices"
                } else {
                    "No valid BTC prices are available"
                }
                "BTC balance for platform insights platformId=$platformId is incomplete: positive BTC prices are " +
                    "missing for $missingBtcPriceIds. $outcome"
            }
        }

        val rankedCryptos = pricedCryptos
            .map { pricedCrypto ->
                RankedPlatformCrypto(
                    pricedCrypto = pricedCrypto,
                    allocationPercentage = pricedCrypto.usdBalance?.let {
                        cryptoInsightsSupport.calculateAllocationPercentage(checkNotNull(totalUsdBalance), it)
                    },
                )
            }
            .sortedWith(
                compareBy<RankedPlatformCrypto> { it.pricedCrypto.usdBalance == null }
                    .thenByDescending { it.pricedCrypto.usdBalance ?: BigDecimal.ZERO }
                    .thenByDescending { it.allocationPercentage ?: Double.NEGATIVE_INFINITY }
                    .thenBy { it.pricedCrypto.crypto?.name.orEmpty() }
                    .thenBy { it.pricedCrypto.holding.coinGeckoId }
            )
        val cryptos = rankedCryptos.map { rankedCrypto ->
            val pricedCrypto = rankedCrypto.pricedCrypto
            val holding = pricedCrypto.holding
            val crypto = pricedCrypto.crypto
            PlatformCryptoInsightResponse(
                holdingId = holding.id
                    ?: throw IllegalStateException("Holding ID is missing for a persisted crypto holding"),
                coingeckoId = holding.coinGeckoId,
                name = crypto?.name,
                symbol = crypto?.symbol,
                image = crypto?.image,
                quantity = holding.holding,
                balances = PlatformInsightsBalanceResponse(pricedCrypto.usdBalance),
                allocationPercentage = rankedCrypto.allocationPercentage,
                valuationStatus = if (pricedCrypto.usdBalance == null) CryptoValuationStatus.UNAVAILABLE else null,
            )
        }

        val remainingCryptos = rankedCryptos
            .filter { it.pricedCrypto.usdBalance != null }
            .drop(TOP_INSIGHT_ITEMS_LIMIT)
        val others = if (remainingCryptos.isEmpty()) {
            null
        } else {
            val othersUsdBalance = remainingCryptos.mapNotNull { it.pricedCrypto.usdBalance }.sumOf { it }
            PlatformCryptosOthersInsightResponse(
                name = "Others",
                balances = PlatformInsightsBalanceResponse(othersUsdBalance),
                allocationPercentage = cryptoInsightsSupport.calculateAllocationPercentage(checkNotNull(totalUsdBalance), othersUsdBalance),
                cryptoCount = remainingCryptos.size,
            )
        }

        return PlatformInsightsResponse(
            platformInfo = PlatformInsightsInfoResponse(
                id = platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted platform"),
                name = platform.name,
                type = platform.type,
            ),
            balances = PlatformInsightsTotalBalanceResponse(
                usd = totalUsdBalance,
                btc = totalBtcBalance,
            ),
            valuation = cryptoInsightsSupport.valuationMetadata(pricing.unpricedCryptoIds.size),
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
                allocationPercentage = platform.usdBalance?.let { balance ->
                    if (totalUsdBalance.compareTo(BigDecimal.ZERO) == 0) {
                        0.0
                    } else {
                        cryptoInsightsSupport.calculateAllocationPercentage(totalUsdBalance, balance)
                    }
                },
            )
        }.sortedWith(
            compareBy<RankedPlatformDistribution> { it.platform.usdBalance == null }
                .thenByDescending { it.platform.usdBalance ?: BigDecimal.ZERO }
                .thenByDescending { it.allocationPercentage ?: Double.NEGATIVE_INFINITY }
                .thenBy { it.platform.platformName }
                .thenBy { it.platform.platformId },
        )
}
