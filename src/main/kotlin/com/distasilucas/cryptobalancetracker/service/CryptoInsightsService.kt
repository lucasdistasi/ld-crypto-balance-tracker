package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.ALL_CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.BTC_BALANCE_SCALE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_CHANGES_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.INSIGHTS_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_CRYPTOS_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.TopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoPriceChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionOthersResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightUsdValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformsOthersInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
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
import com.distasilucas.cryptobalancetracker.model.response.PlatformsBalanceInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryBalancesResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryChange24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryCurrencyChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryPercentageChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformerResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptosResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.annotation.Cacheable
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

private const val TOP_CRYPTOS_LIMIT = 10
private const val TOP_PLATFORMS_LIMIT = 10
private const val TOP_INSIGHT_ITEMS_LIMIT = 10

private data class PricedCryptoPlatformInsight(
    val platformId: UUID,
    val platformName: String,
    val quantity: BigDecimal,
    val usdBalance: BigDecimal?,
    val allocationPercentage: Double?,
)

private data class PricedPlatformCrypto(
    val holding: CryptoHoldingEntity,
    val crypto: CryptoResponse?,
    val usdBalance: BigDecimal?,
)

private data class RankedPlatformCrypto(
    val pricedCrypto: PricedPlatformCrypto,
    val allocationPercentage: Double?,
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
    val usdBalance: BigDecimal?,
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

private data class CryptoPricingResult(
    val cryptosById: Map<String, CryptoResponse>,
    val usdPricesByCryptoId: Map<String, BigDecimal>,
    val unpricedCryptoIds: Set<String>,
)

private data class CurrentPortfolioBalances(
    val usd: BigDecimal?,
    val btc: BigDecimal?,
)

private data class RankedPlatformDistribution(
    val platform: PricedPlatformDistribution,
    val allocationPercentage: Double?,
)

@Service
class CryptoInsightsService(
    private val cryptoHoldingRepository: CryptoHoldingRepository,
    private val cryptoService: CryptoService,
    private val platformService: PlatformService,
    private val dateBalanceRepository: DateBalanceRepository,
    private val clock: Clock,
) {

    private val log = KotlinLogging.logger("CryptoInsightsService")

    @Cacheable(cacheNames = [INSIGHTS_SUMMARY_CACHE], sync = true)
    fun retrieveInsightsSummary(): InsightsSummaryResponse {
        log.debug { "Retrieving portfolio insights summary" }

        val holdings = cryptoHoldingRepository.findAll().toList()
        val holdingsByCryptoId = positiveHoldings(holdings, "portfolio summary")
            .groupBy(CryptoHoldingEntity::coinGeckoId)
        val cryptoIds = holdingsByCryptoId.keys
        val pricing = if (cryptoIds.isEmpty()) {
            CryptoPricingResult(
                cryptosById = emptyMap(),
                usdPricesByCryptoId = emptyMap(),
                unpricedCryptoIds = emptySet(),
            )
        } else {
            retrieveCryptoPricing(cryptoIds, "portfolio summary")
        }

        val today = LocalDate.now(clock)
        val todayBalance = dateBalanceRepository.findByDate(today)
        val yesterdayBalance = dateBalanceRepository.findByDate(today.minusDays(1))
        val currentBalances = if (todayBalance == null) {
            calculateCurrentBalances(holdingsByCryptoId, pricing)
        } else {
            null
        }
        val totalUsdBalance = currentBalances?.usd ?: todayBalance?.balance
        val totalBtcBalance = currentBalances?.btc ?: todayBalance?.btcBalance
        val liquidity = calculateLiquidity(holdingsByCryptoId, pricing)
        val topPerformers = if (cryptoIds.isEmpty()) {
            TopPerformers24hResponse(null, null)
        } else {
            cryptoService.retrieveTopPerformers24h(cryptoIds)
        }

        return InsightsSummaryResponse(
            balances = SummaryBalancesResponse(
                total = SummaryTotalBalanceResponse(totalUsdBalance, totalBtcBalance),
                liquidity = liquidity,
            ),
            change24h = SummaryChange24hResponse(
                usd = calculateBalanceChange(totalUsdBalance, yesterdayBalance?.balance),
                btc = calculateBalanceChange(totalBtcBalance, yesterdayBalance?.btcBalance),
            ),
            topPerformers24h = SummaryTopPerformers24hResponse(
                best = toSummaryTopPerformer(topPerformers.best),
                worst = toSummaryTopPerformer(topPerformers.worst),
            ),
            valuation = valuationMetadata(pricing.unpricedCryptoIds.size),
        )
    }

    @Cacheable(cacheNames = [TOP_CRYPTOS_CACHE], sync = true)
    fun retrieveTopCryptos(): TopCryptosResponse {
        log.debug { "Retrieving top $TOP_CRYPTOS_LIMIT cryptos by USD balance" }

        val holdingsByCryptoId = positiveHoldings(cryptoHoldingRepository.findAll(), "top crypto insights")
            .groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return TopCryptosResponse(cryptos = emptyList())
        }

        val pricing = retrieveCryptoPricing(holdingsByCryptoId.keys, "top crypto insights")

        val topCryptos = holdingsByCryptoId.mapNotNull { [coinGeckoId, holdings] ->
            val crypto = pricing.cryptosById[coinGeckoId] ?: return@mapNotNull null
            val price = pricing.usdPricesByCryptoId[coinGeckoId] ?: return@mapNotNull null
            TopCryptoBalanceResponse(
                ticker = crypto.symbol,
                balance = holdings.sumOf(CryptoHoldingEntity::holding) * price,
            )
        }
            .sortedWith(compareByDescending<TopCryptoBalanceResponse> { it.balance }.thenBy { it.ticker })
            .take(TOP_CRYPTOS_LIMIT)

        return TopCryptosResponse(
            valuation = valuationMetadata(pricing.unpricedCryptoIds.size),
            cryptos = topCryptos,
        )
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
                balances = CryptoInsightsBalanceResponse(BigDecimal.ZERO),
                cryptos = emptyList(),
            )
        }

        val cryptosById = cryptoService.retrieveAllByIds(holdingsByCryptoId.keys)
            .associateBy(CryptoResponse::coingeckoId)

        val aggregatedCryptos = holdingsByCryptoId.map { [coingeckoId, holdings] ->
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

            val usdPrice = crypto.price.usd.takeIf { it > BigDecimal.ZERO }
            if (usdPrice == null) {
                log.warn {
                    "USD price '${crypto.price.usd}' is not positive for coingeckoId=$coingeckoId; " +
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
        val hasValuedCryptos = unpricedCryptoCount < aggregatedCryptos.size
        val orderedCryptos = aggregatedCryptos.sortedWith(
            compareBy<AggregatedCryptoInsight> { it.usdBalance == null }
                .thenByDescending { it.usdBalance ?: BigDecimal.ZERO }
                .thenBy { it.crypto?.name.orEmpty() }
                .thenBy(AggregatedCryptoInsight::coingeckoId)
        )

        return AllCryptoInsightsResponse(
            balances = CryptoInsightsBalanceResponse(
                if (hasValuedCryptos) totalUsdBalance else null,
            ),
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
                    quantity = aggregatedCrypto.quantity,
                    price = CryptoInsightPriceResponse(
                        usd = aggregatedCrypto.usdPrice,
                        btc = crypto?.price?.btc,
                    ),
                    balances = CryptoInsightUsdValueResponse(usdBalance),
                    allocationPercentage = usdBalance?.let {
                        calculateAllocationPercentage(totalUsdBalance, it)
                    },
                    priceChange = crypto?.let {
                        AllCryptoPriceChangeResponse(
                            changePercentageIn24h = it.priceChange.changePercentageIn24h,
                            changePercentageIn7d = it.priceChange.changePercentageIn7d,
                            changePercentageIn30d = it.priceChange.changePercentageIn30d,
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
                balances = CryptoDistributionBalanceResponse(BigDecimal.ZERO),
                topCryptosLimit = TOP_CRYPTOS_LIMIT,
                cryptos = emptyList(),
                others = null,
            )
        }

        val pricing = retrieveCryptoPricing(holdingsByCryptoId.keys, "crypto distribution")

        val pricedCryptos = holdingsByCryptoId.mapNotNull { [coingeckoId, holdings] ->
            val crypto = pricing.cryptosById[coingeckoId] ?: return@mapNotNull null
            val price = pricing.usdPricesByCryptoId[coingeckoId] ?: return@mapNotNull null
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
                balances = CryptoDistributionBalanceResponse(pricedCrypto.usdBalance),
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
                balances = CryptoDistributionBalanceResponse(othersUsdBalance),
                allocationPercentage = calculateAllocationPercentage(totalUsdBalance, othersUsdBalance),
                cryptoCount = remainingCryptos.size,
            )
        }

        return CryptoDistributionResponse(
            balances = CryptoDistributionBalanceResponse(
                if (pricedCryptos.isEmpty()) null else totalUsdBalance,
            ),
            valuation = valuationMetadata(pricing.unpricedCryptoIds.size),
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
                balances = PlatformDistributionBalanceResponse(BigDecimal.ZERO),
                topPlatformsLimit = TOP_PLATFORMS_LIMIT,
                platforms = emptyList(),
                others = null,
            )
        }

        val holdingsByPlatformId = holdings.groupBy {
            it.platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted crypto holding")
        }
        val pricing = retrieveCryptoPricing(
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
                allocationPercentage = calculateAllocationPercentage(totalUsdBalance, othersUsdBalance),
                platformCount = remainingPlatforms.size,
            )
        }

        return PlatformDistributionResponse(
            balances = PlatformDistributionBalanceResponse(
                if (pricedPlatforms.isEmpty()) null else totalUsdBalance,
            ),
            valuation = valuationMetadata(pricing.unpricedCryptoIds.size),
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

        val holdings = positiveHoldings(
            cryptoHoldingRepository.findAllWithPlatform(),
            "all-platform balance insights",
        )
        val pricing = if (holdings.isEmpty()) {
            CryptoPricingResult(emptyMap(), emptyMap(), emptySet())
        } else {
            retrieveCryptoPricing(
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
            valuation = valuationMetadata(pricing.unpricedCryptoIds.size),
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

    @Cacheable(cacheNames = [CRYPTO_CHANGES_CACHE], sync = true)
    fun retrieveCryptoChanges(): CryptoChangesResponse {
        log.debug { "Retrieving 24-hour changes for owned cryptos" }

        val holdingsByCryptoId = positiveHoldings(cryptoHoldingRepository.findAll(), "crypto changes")
            .groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return CryptoChangesResponse(cryptos = emptyList())
        }

        val pricing = retrieveCryptoPricing(holdingsByCryptoId.keys, "crypto changes")

        val cryptos = holdingsByCryptoId.map { [coingeckoId, _] ->
            val crypto = pricing.cryptosById[coingeckoId]
            CryptoChangeResponse(
                coingeckoId = coingeckoId,
                symbol = crypto?.symbol,
                price = pricing.usdPricesByCryptoId[coingeckoId],
                percentageChange = crypto?.priceChange?.changePercentageIn24h,
                valuationStatus = if (coingeckoId in pricing.unpricedCryptoIds) {
                    CryptoValuationStatus.UNAVAILABLE
                } else {
                    null
                },
            )
        }.sortedWith(
            compareBy<CryptoChangeResponse> { it.valuationStatus != null }
                .thenByDescending { it.percentageChange ?: Double.NEGATIVE_INFINITY }
                .thenBy { it.symbol.orEmpty() }
                .thenBy(CryptoChangeResponse::coingeckoId)
        )

        return CryptoChangesResponse(
            valuation = valuationMetadata(pricing.unpricedCryptoIds.size),
            cryptos = cryptos,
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

        val crypto = cryptoService.retrieveAllByIds(setOf(coingeckoCryptoId))
            .firstOrNull { it.coingeckoId == coingeckoCryptoId }
        val usdPrice = crypto?.price?.usd?.takeIf { it > BigDecimal.ZERO }
        logCryptoValuationWarning(coingeckoCryptoId, crypto, usdPrice)

        val totalQuantity = holdings.sumOf(CryptoHoldingEntity::holding)
        val totalUsdBalance = usdPrice?.multiply(totalQuantity)
        val rankedPlatforms = holdings
            .groupBy {
                it.platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted crypto holding")
            }
            .map { [platformId, platformHoldings] ->
                val platform = platformHoldings.first().platform
                val quantity = platformHoldings.sumOf(CryptoHoldingEntity::holding)
                val usdBalance = usdPrice?.multiply(quantity)

                PricedCryptoPlatformInsight(
                    platformId = platformId,
                    platformName = platform.name,
                    quantity = quantity,
                    usdBalance = usdBalance,
                    allocationPercentage = if (usdBalance == null || totalUsdBalance == null) {
                        null
                    } else {
                        calculateAllocationPercentage(totalUsdBalance, usdBalance)
                    },
                )
            }
            .sortedWith(
                compareBy<PricedCryptoPlatformInsight> { it.usdBalance == null }
                    .thenByDescending { it.usdBalance ?: BigDecimal.ZERO }
                    .thenByDescending { it.allocationPercentage ?: Double.NEGATIVE_INFINITY }
                    .thenBy(PricedCryptoPlatformInsight::platformName)
                    .thenBy(PricedCryptoPlatformInsight::platformId)
            )
        val platformInsights = rankedPlatforms.map { platform ->
            CryptoPlatformInsightResponse(
                platformId = platform.platformId,
                platformName = platform.platformName,
                quantity = platform.quantity,
                balances = CryptoInsightsBalanceResponse(platform.usdBalance),
                allocationPercentage = platform.allocationPercentage,
            )
        }

        val remainingPlatforms = rankedPlatforms.drop(TOP_INSIGHT_ITEMS_LIMIT)
        val others = if (usdPrice == null || remainingPlatforms.isEmpty()) {
            null
        } else {
            val othersQuantity = remainingPlatforms.sumOf(PricedCryptoPlatformInsight::quantity)
            val othersUsdBalance = remainingPlatforms.mapNotNull(PricedCryptoPlatformInsight::usdBalance)
                .takeIf { it.size == remainingPlatforms.size }
                ?.sumOf { it }
            CryptoPlatformsOthersInsightResponse(
                name = "Others",
                quantity = othersQuantity,
                balances = CryptoInsightsBalanceResponse(othersUsdBalance),
                allocationPercentage = if (totalUsdBalance == null || othersUsdBalance == null) {
                    null
                } else {
                    calculateAllocationPercentage(totalUsdBalance, othersUsdBalance)
                },
                platformCount = remainingPlatforms.size,
            )
        }

        return CryptoInsightsResponse(
            cryptoInfo = CryptoInsightsInfoResponse(
                coingeckoId = coingeckoCryptoId,
                name = crypto?.name,
                symbol = crypto?.symbol,
                image = crypto?.image,
                price = CryptoInsightsPriceResponse(
                    usd = usdPrice,
                    btc = crypto?.price?.btc,
                ),
                valuationStatus = if (usdPrice == null) CryptoValuationStatus.UNAVAILABLE else null,
            ),
            quantity = totalQuantity,
            balances = CryptoInsightsBalanceResponse(totalUsdBalance),
            valuation = valuationMetadata(if (usdPrice == null) 1 else 0),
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
                balances = PlatformInsightsBalanceResponse(BigDecimal.ZERO),
                topCryptosLimit = TOP_INSIGHT_ITEMS_LIMIT,
                cryptos = emptyList(),
                others = null,
            )
        }

        val pricing = retrieveCryptoPricing(
            coingeckoIds = holdings.mapTo(mutableSetOf(), CryptoHoldingEntity::coinGeckoId),
            context = "platform insights for platformId=$platformId",
        )
        val pricedCryptos = holdings.map { holding ->
            val crypto = pricing.cryptosById[holding.coinGeckoId]
            val price = pricing.usdPricesByCryptoId[holding.coinGeckoId]
            PricedPlatformCrypto(
                holding = holding,
                crypto = crypto,
                usdBalance = price?.let { holding.holding * it },
            )
        }

        val valuedCryptoBalances = pricedCryptos.mapNotNull(PricedPlatformCrypto::usdBalance)
        val totalUsdBalance = valuedCryptoBalances.takeIf { it.isNotEmpty() }?.sumOf { it }
        val rankedCryptos = pricedCryptos
            .map { pricedCrypto ->
                RankedPlatformCrypto(
                    pricedCrypto = pricedCrypto,
                    allocationPercentage = pricedCrypto.usdBalance?.let {
                        calculateAllocationPercentage(checkNotNull(totalUsdBalance), it)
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
                allocationPercentage = calculateAllocationPercentage(checkNotNull(totalUsdBalance), othersUsdBalance),
                cryptoCount = remainingCryptos.size,
            )
        }

        return PlatformInsightsResponse(
            platformInfo = PlatformInsightsInfoResponse(
                id = platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted platform"),
                name = platform.name,
                type = platform.type,
            ),
            balances = PlatformInsightsBalanceResponse(totalUsdBalance),
            valuation = valuationMetadata(pricing.unpricedCryptoIds.size),
            topCryptosLimit = TOP_INSIGHT_ITEMS_LIMIT,
            cryptos = cryptos,
            others = others,
        )
    }

    private fun positiveHoldings(holdings: List<CryptoHoldingEntity>, context: String): List<CryptoHoldingEntity> {
        val [positiveHoldings, ignoredHoldings] = holdings.partition { it.holding > BigDecimal.ZERO }

        ignoredHoldings.forEach { holding ->
            log.warn {
                "Ignoring non-positive holding id=${holding.id} coingeckoId=${holding.coinGeckoId} " +
                        "quantity=${holding.holding} during $context"
            }
        }

        return positiveHoldings
    }

    private fun retrieveCryptoPricing(
        coingeckoIds: Set<String>,
        context: String,
    ): CryptoPricingResult {
        val cryptosById = cryptoService.retrieveAllByIds(coingeckoIds)
            .associateBy(CryptoResponse::coingeckoId)

        val usdPricesByCryptoId = mutableMapOf<String, BigDecimal>()
        val unpricedCryptoIds = mutableSetOf<String>()

        coingeckoIds.forEach { coingeckoId ->
            val crypto = cryptosById[coingeckoId]
                ?: run {
                    log.warn {
                        "Crypto with coingeckoId=$coingeckoId was not found in ld-crypto-service; " +
                                "returning partial $context"
                    }
                    unpricedCryptoIds += coingeckoId
                    return@forEach
                }

            val usdPrice = crypto.price.usd.takeIf { it > BigDecimal.ZERO }
            if (usdPrice == null) {
                log.warn {
                    "USD price '${crypto.price.usd}' is not positive for coingeckoId=$coingeckoId; " +
                            "returning partial $context"
                }
                unpricedCryptoIds += coingeckoId
            } else {
                usdPricesByCryptoId[coingeckoId] = usdPrice
            }
        }

        return CryptoPricingResult(
            cryptosById = cryptosById,
            usdPricesByCryptoId = usdPricesByCryptoId,
            unpricedCryptoIds = unpricedCryptoIds,
        )
    }

    private fun calculateCurrentBalances(
        holdingsByCryptoId: Map<String, List<CryptoHoldingEntity>>,
        pricing: CryptoPricingResult,
    ): CurrentPortfolioBalances {
        if (holdingsByCryptoId.isEmpty()) {
            return CurrentPortfolioBalances(usd = BigDecimal.ZERO, btc = BigDecimal.ZERO)
        }

        var usdBalance = BigDecimal.ZERO
        var btcBalance = BigDecimal.ZERO
        var hasValidUsdPrice = false
        var hasValidBtcPrice = false
        val missingBtcPriceIds = mutableSetOf<String>()

        holdingsByCryptoId.forEach { [cryptoId, holdings] ->
            val quantity = holdings.sumOf(CryptoHoldingEntity::holding)

            val usdPrice = pricing.usdPricesByCryptoId[cryptoId]
            if (usdPrice != null) {
                usdBalance += quantity.multiply(usdPrice)
                hasValidUsdPrice = true
            }

            val btcPrice = pricing.cryptosById[cryptoId]?.price?.btc?.takeIf { it > BigDecimal.ZERO }

            if (btcPrice == null) {
                missingBtcPriceIds += cryptoId
            } else {
                btcBalance += quantity.multiply(btcPrice)
                hasValidBtcPrice = true
            }
        }

        if (missingBtcPriceIds.isNotEmpty()) {
            log.warn {
                val valuation = if (hasValidBtcPrice) {
                    "Including only cryptos with valid BTC prices"
                } else {
                    "No valid BTC prices are available"
                }
                "BTC balance for portfolio summary is incomplete: positive BTC prices are missing for " +
                    "$missingBtcPriceIds. $valuation"
            }
        }

        return CurrentPortfolioBalances(
            usdBalance.takeIf { hasValidUsdPrice },
            btcBalance.takeIf { hasValidBtcPrice }?.setScale(BTC_BALANCE_SCALE, RoundingMode.HALF_UP),
        )
    }

    private fun calculateLiquidity(
        holdingsByCryptoId: Map<String, List<CryptoHoldingEntity>>,
        pricing: CryptoPricingResult,
    ): BigDecimal? {
        val unclassifiedCryptoExists = pricing.unpricedCryptoIds.any { cryptoId ->
            pricing.cryptosById[cryptoId] == null
        }
        val stablecoinIds = holdingsByCryptoId.keys.filter { cryptoId ->
            pricing.cryptosById[cryptoId]?.stablecoin == true
        }
        val valuedStablecoinBalances = stablecoinIds.mapNotNull { cryptoId ->
            val price = pricing.usdPricesByCryptoId[cryptoId] ?: return@mapNotNull null
            val quantity = holdingsByCryptoId.getValue(cryptoId).sumOf(CryptoHoldingEntity::holding)
            quantity.multiply(price)
        }
        val unpricedStablecoinExists = stablecoinIds.any { it !in pricing.usdPricesByCryptoId }

        return when {
            valuedStablecoinBalances.isNotEmpty() -> valuedStablecoinBalances.sumOf { it }
            unclassifiedCryptoExists || unpricedStablecoinExists -> null
            else -> BigDecimal.ZERO
        }
    }

    private fun calculateBalanceChange(
        currentBalance: BigDecimal?,
        previousBalance: BigDecimal?,
    ): SummaryCurrencyChangeResponse? {
        if (currentBalance == null || previousBalance == null) {
            return null
        }

        val absoluteChange = currentBalance.subtract(previousBalance)
        val percentageChange = if (previousBalance.compareTo(BigDecimal.ZERO) == 0) {
            if (currentBalance.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else BigDecimal("100.00")
        } else {
            absoluteChange
                .multiply(BigDecimal("100"))
                .divide(previousBalance, 2, RoundingMode.HALF_UP)
        }

        return SummaryCurrencyChangeResponse(
            amount = absoluteChange,
            percentage = percentageChange.toDouble(),
        )
    }

    private fun toSummaryTopPerformer(crypto: CryptoResponse?): SummaryTopPerformerResponse? {
        if (crypto == null || crypto.stablecoin) {
            return null
        }

        val usdPrice = crypto.price.usd.takeIf { it > BigDecimal.ZERO } ?: return null

        return SummaryTopPerformerResponse(
            id = crypto.coingeckoId,
            name = crypto.name,
            symbol = crypto.symbol,
            image = crypto.image,
            price = CryptoInsightsPriceResponse(
                usd = usdPrice,
                btc = crypto.price.btc,
            ),
            change24h = SummaryPercentageChangeResponse(crypto.priceChange.changePercentageIn24h),
        )
    }

    private fun valuationMetadata(unpricedCryptoCount: Int): CryptoInsightsValuationResponse? =
        if (unpricedCryptoCount == 0) {
            null
        } else {
            CryptoInsightsValuationResponse(
                complete = false,
                unpricedCryptoCount = unpricedCryptoCount,
            )
        }

    private fun calculateAllocationPercentage(totalBalance: BigDecimal, platformBalance: BigDecimal): Double =
        platformBalance
            .multiply(BigDecimal("100"))
            .divide(totalBalance, 2, RoundingMode.HALF_UP)
            .toDouble()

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
                        calculateAllocationPercentage(totalUsdBalance, balance)
                    }
                },
            )
        }.sortedWith(
            compareBy<RankedPlatformDistribution> { it.platform.usdBalance == null }
                .thenByDescending { it.platform.usdBalance ?: BigDecimal.ZERO }
                .thenByDescending { it.allocationPercentage ?: Double.NEGATIVE_INFINITY }
                .thenBy { it.platform.platformName }
                .thenBy { it.platform.platformId }
        )

    private fun logCryptoValuationWarning(
        coingeckoCryptoId: String,
        crypto: CryptoResponse?,
        usdPrice: BigDecimal?,
    ) {
        if (crypto == null) {
            log.warn {
                "Crypto with coingeckoId=$coingeckoCryptoId was not found in ld-crypto-service; " +
                        "returning crypto insights without valuation"
            }
        } else if (usdPrice == null) {
            log.warn {
                "USD price '${crypto.price.usd}' is not positive for coingeckoId=$coingeckoCryptoId; " +
                        "returning crypto insights without valuation"
            }
        }
    }
}
