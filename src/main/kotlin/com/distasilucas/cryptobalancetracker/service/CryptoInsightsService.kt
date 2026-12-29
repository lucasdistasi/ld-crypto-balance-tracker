package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.ALL_CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.ASSET_ALLOCATION_CACHE
import com.distasilucas.cryptobalancetracker.constants.BTC_BALANCE_SCALE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_CHANGES_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_CRYPTOS_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.mapper.toResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.transaction.CryptoSnapshotRequest
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoPriceChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.AssetAllocationItemResponse
import com.distasilucas.cryptobalancetracker.model.response.AssetAllocationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionOthersResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightUsdValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsDetailedBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformsOthersInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptosResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.service.external.TransactionServiceClient
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.annotation.Cacheable
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

private const val TOP_CRYPTOS_LIMIT = 10
private const val TOP_INSIGHT_ITEMS_LIMIT = 10
private const val BITCOIN_COINGECKO_ID = "bitcoin"

private enum class AssetAllocationType(val responseType: String) {
    BITCOIN("bitcoin"),
    STABLECOINS("stablecoins"),
    ALTCOINS("altcoins"),
}

private data class PricedAssetAllocation(
    val usdBalance: BigDecimal?,
    val btcBalance: BigDecimal?,
)

private data class PricedCryptoPlatformInsight(
    val platformId: UUID,
    val holdingId: UUID,
    val platformName: String,
    val quantity: BigDecimal,
    val usdBalance: BigDecimal?,
    val btcBalance: BigDecimal?,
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

private data class AggregatedCryptoInsight(
    val coingeckoId: String,
    val crypto: CryptoResponse?,
    val quantity: BigDecimal,
    val usdPrice: BigDecimal?,
) {
    val usdBalance: BigDecimal?
        get() = usdPrice?.multiply(quantity)
}

@Service
class CryptoInsightsService(
    private val cryptoHoldingRepository: CryptoHoldingRepository,
    private val cryptoService: CryptoService,
    private val insightsSupport: CryptoInsightsSupport,
    private val transactionServiceClient: TransactionServiceClient,
) {

    private val log = KotlinLogging.logger("CryptoInsightsService")

    @Cacheable(cacheNames = [TOP_CRYPTOS_CACHE], sync = true)
    fun retrieveTopCryptos(): TopCryptosResponse {
        log.debug { "Retrieving top $TOP_CRYPTOS_LIMIT cryptos by USD balance" }

        val holdingsByCryptoId =
            insightsSupport.positiveHoldings(cryptoHoldingRepository.findAll(), "top crypto insights")
                .groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return TopCryptosResponse(cryptos = emptyList())
        }

        val pricing = insightsSupport.retrieveCryptoPricing(holdingsByCryptoId.keys, "top crypto insights")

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
            valuation = insightsSupport.valuationMetadata(pricing.unpricedCryptoIds.size),
            cryptos = topCryptos,
        )
    }

    @Cacheable(cacheNames = [ALL_CRYPTO_INSIGHTS_CACHE], sync = true)
    fun retrieveAllCryptoInsights(): AllCryptoInsightsResponse {
        log.debug { "Retrieving insights for all owned cryptos" }

        val holdingsByCryptoId = insightsSupport.positiveHoldings(
            cryptoHoldingRepository.findAll(),
            "all crypto insights",
        ).groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return AllCryptoInsightsResponse(
                balances = CryptoInsightsBalanceResponse(BigDecimal.ZERO),
                cryptos = emptyList(),
            )
        }

        val cryptosMap = cryptoService.retrieveAllByIds(holdingsByCryptoId.keys)
            .associateBy(CryptoResponse::coingeckoId)

        val aggregatedCryptos = holdingsByCryptoId.map { [coingeckoId, holdings] ->
            val quantity = holdings.sumOf(CryptoHoldingEntity::holding)
            val crypto = cryptosMap[coingeckoId]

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
        val cryptosSnapshotMap = aggregatedCryptos.mapNotNull { crypto ->
            val currentPrice = crypto.usdPrice ?: return@mapNotNull null
            crypto.coingeckoId to CryptoSnapshotRequest(currentPrice, crypto.quantity)
        }.toMap()
        val historicalSummariesByCryptoId = transactionServiceClient.retrieveHistoricalSummary(cryptosSnapshotMap)
            .mapValues { [_, summary] -> summary.toResponse() }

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
                        insightsSupport.calculateAllocationPercentage(totalUsdBalance, it)
                    },
                    priceChange = crypto?.let {
                        AllCryptoPriceChangeResponse(
                            changePercentageIn24h = it.priceChange.changePercentageIn24h,
                            changePercentageIn7d = it.priceChange.changePercentageIn7d,
                            changePercentageIn30d = it.priceChange.changePercentageIn30d,
                        )
                    },
                    historicalSummary = historicalSummariesByCryptoId[aggregatedCrypto.coingeckoId],
                    valuationStatus = if (usdBalance == null) CryptoValuationStatus.UNAVAILABLE else null,
                )
            },
        )
    }

    @Cacheable(cacheNames = [CRYPTO_DISTRIBUTION_CACHE], sync = true)
    fun retrieveCryptoDistribution(): CryptoDistributionResponse {
        log.debug { "Retrieving full crypto portfolio distribution" }

        val holdingsByCryptoId = insightsSupport.positiveHoldings(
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

        val pricing = insightsSupport.retrieveCryptoPricing(holdingsByCryptoId.keys, "crypto distribution")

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
                allocationPercentage = insightsSupport.calculateAllocationPercentage(
                    totalUsdBalance,
                    pricedCrypto.usdBalance
                ),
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
                allocationPercentage = insightsSupport.calculateAllocationPercentage(totalUsdBalance, othersUsdBalance),
                cryptoCount = remainingCryptos.size,
            )
        }

        return CryptoDistributionResponse(
            balances = CryptoDistributionBalanceResponse(
                if (pricedCryptos.isEmpty()) null else totalUsdBalance,
            ),
            valuation = insightsSupport.valuationMetadata(pricing.unpricedCryptoIds.size),
            topCryptosLimit = TOP_CRYPTOS_LIMIT,
            cryptos = cryptoResponses,
            others = others,
        )
    }

    @Cacheable(cacheNames = [ASSET_ALLOCATION_CACHE], sync = true)
    fun retrieveAssetAllocation(): AssetAllocationResponse {
        log.debug { "Retrieving portfolio allocation by asset category" }

        val holdingsByCryptoId = insightsSupport.positiveHoldings(
            cryptoHoldingRepository.findAll(),
            "asset allocation",
        ).groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return emptyAssetAllocationResponse()
        }

        val pricing = insightsSupport.retrieveCryptoPricing(holdingsByCryptoId.keys, "asset allocation")
        val assetsByType = AssetAllocationType.entries.associateWith { mutableListOf<PricedAssetAllocation>() }
        val incompletelyValuedCryptoIds = pricing.unpricedCryptoIds.toMutableSet()

        addPricedAssetAllocations(
            holdingsByCryptoId,
            pricing,
            assetsByType,
            incompletelyValuedCryptoIds,
        )

        return createAssetAllocationResponse(assetsByType, incompletelyValuedCryptoIds)
    }

    private fun emptyAssetAllocationResponse() = AssetAllocationResponse(
        assets = AssetAllocationType.entries.map { type ->
            AssetAllocationItemResponse(
                type = type.responseType,
                balanceUsd = BigDecimal.ZERO,
                balanceBtc = BigDecimal.ZERO,
                allocationPercentage = 0.0,
            )
        },
    )

    private fun addPricedAssetAllocations(
        holdingsByCryptoId: Map<String, List<CryptoHoldingEntity>>,
        pricing: CryptoPricingResult,
        assetsByType: Map<AssetAllocationType, MutableList<PricedAssetAllocation>>,
        incompletelyValuedCryptoIds: MutableSet<String>,
    ) {
        holdingsByCryptoId.forEach { [coinGeckoId, holdings] ->
            val crypto = pricing.cryptosById[coinGeckoId]
            if (crypto == null) {
                // TODO: Investigate why this held CoinGecko ID is absent from ld-crypto-service.
                // retrieveAllByIds calls GET /v1/cryptos?ids=..., which only returns already-stored
                // cryptos; it does not fetch missing IDs from aggregators. Without the response we
                // cannot read the stablecoin flag, so this holding is omitted from all three groups
                // and counted as unpriced by CryptoInsightsSupport. Check the upstream catalog/write
                // flow and whether the holding's stored CoinMarketCap ID can support a safe backfill.
                log.warn { "Holding with CoinGecko ID $coinGeckoId is absent from ld-crypto-service" }
                return@forEach
            }

            val quantity = holdings.sumOf(CryptoHoldingEntity::holding)
            val usdPrice = pricing.usdPricesByCryptoId[coinGeckoId]
            val btcPrice = if (coinGeckoId == BITCOIN_COINGECKO_ID) {
                BigDecimal.ONE
            } else {
                crypto.price.btc?.takeIf { it > BigDecimal.ZERO }
            }

            if (btcPrice == null) {
                incompletelyValuedCryptoIds += coinGeckoId
                log.warn {
                    "BTC price '${crypto.price.btc}' is not positive for coingeckoId=$coinGeckoId; " +
                            "returning partial asset allocation"
                }
            }

            val assetType = when {
                coinGeckoId == BITCOIN_COINGECKO_ID -> AssetAllocationType.BITCOIN
                crypto.stablecoin -> AssetAllocationType.STABLECOINS
                else -> AssetAllocationType.ALTCOINS
            }

            assetsByType.getValue(assetType) += PricedAssetAllocation(
                usdBalance = usdPrice?.multiply(quantity),
                btcBalance = calculateBtcBalance(quantity, btcPrice, coinGeckoId),
            )
        }
    }

    private fun createAssetAllocationResponse(
        assetsByType: Map<AssetAllocationType, List<PricedAssetAllocation>>,
        incompletelyValuedCryptoIds: Set<String>,
    ): AssetAllocationResponse {
        val totalUsdBalance = assetsByType.values
            .flatten()
            .mapNotNull(PricedAssetAllocation::usdBalance)
            .sumOf { it }

        return AssetAllocationResponse(
            assets = AssetAllocationType.entries.map { type ->
                val categoryAssets = assetsByType.getValue(type)
                val usdBalance = aggregateCategoryBalance(categoryAssets, PricedAssetAllocation::usdBalance)
                val btcBalance = aggregateCategoryBalance(categoryAssets, PricedAssetAllocation::btcBalance)

                AssetAllocationItemResponse(
                    type = type.responseType,
                    balanceUsd = usdBalance,
                    balanceBtc = btcBalance,
                    allocationPercentage = when {
                        categoryAssets.isEmpty() -> 0.0
                        usdBalance == null || totalUsdBalance <= BigDecimal.ZERO -> null
                        else -> insightsSupport.calculateAllocationPercentage(totalUsdBalance, usdBalance)
                    },
                )
            },
            valuation = insightsSupport.valuationMetadata(incompletelyValuedCryptoIds.size),
        )
    }

    @Cacheable(cacheNames = [CRYPTO_CHANGES_CACHE], sync = true)
    fun retrieveCryptoChanges(): CryptoChangesResponse {
        log.debug { "Retrieving 24-hour changes for owned cryptos" }

        val holdingsByCryptoId = insightsSupport.positiveHoldings(cryptoHoldingRepository.findAll(), "crypto changes")
            .groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return CryptoChangesResponse(cryptos = emptyList())
        }

        val pricing = insightsSupport.retrieveCryptoPricing(holdingsByCryptoId.keys, "crypto changes")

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
            valuation = insightsSupport.valuationMetadata(pricing.unpricedCryptoIds.size),
            cryptos = cryptos,
        )
    }

    @Cacheable(cacheNames = [CRYPTO_INSIGHTS_CACHE], key = "#coingeckoCryptoId", sync = true)
    fun retrieveCryptoInsights(coingeckoCryptoId: String): CryptoInsightsResponse {
        log.debug { "Retrieving insights for crypto with coingeckoId=$coingeckoCryptoId" }

        val holdings = insightsSupport.positiveHoldings(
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
        val btcPrice = when {
            coingeckoCryptoId == BITCOIN_COINGECKO_ID -> BigDecimal.ONE
            else -> crypto?.price?.btc?.takeIf { it > BigDecimal.ZERO }
        }
        logCryptoValuationWarning(coingeckoCryptoId, crypto, usdPrice)

        val totalQuantity = holdings.sumOf(CryptoHoldingEntity::holding)
        val totalUsdBalance = usdPrice?.multiply(totalQuantity)
        val totalBtcBalance = calculateBtcBalance(totalQuantity, btcPrice, coingeckoCryptoId)
        val rankedPlatforms = holdings.groupBy {
            it.platform.id ?: throw IllegalStateException("Platform ID is missing for a persisted crypto holding")
        }.map { [platformId, platformHoldings] ->
            val holding = platformHoldings.singleOrNull()
                ?: throw IllegalStateException(
                    "Expected exactly one holding for coingeckoId=$coingeckoCryptoId and platformId=$platformId, " +
                            "found ${platformHoldings.size}",
                )
            val holdingId = holding.id
                ?: throw IllegalStateException("Holding ID is missing for a persisted crypto holding")
            val platform = holding.platform
            val quantity = platformHoldings.sumOf(CryptoHoldingEntity::holding)
            val usdBalance = usdPrice?.multiply(quantity)
            val btcBalance = calculateBtcBalance(quantity, btcPrice, coingeckoCryptoId)

            PricedCryptoPlatformInsight(
                platformId = platformId,
                holdingId = holdingId,
                platformName = platform.name,
                quantity = quantity,
                usdBalance = usdBalance,
                btcBalance = btcBalance,
                allocationPercentage = if (usdBalance == null || totalUsdBalance == null) {
                    null
                } else {
                    insightsSupport.calculateAllocationPercentage(totalUsdBalance, usdBalance)
                },
            )
        }.sortedWith(
            compareBy<PricedCryptoPlatformInsight> { it.usdBalance == null }
                .thenByDescending { it.usdBalance ?: BigDecimal.ZERO }
                .thenByDescending { it.allocationPercentage ?: Double.NEGATIVE_INFINITY }
                .thenBy(PricedCryptoPlatformInsight::platformName)
                .thenBy(PricedCryptoPlatformInsight::platformId)
        )
        val platformInsights = rankedPlatforms.map { platform ->
            CryptoPlatformInsightResponse(
                platformId = platform.platformId,
                holdingId = platform.holdingId,
                platformName = platform.platformName,
                quantity = platform.quantity,
                balances = CryptoInsightsDetailedBalanceResponse(
                    usd = platform.usdBalance,
                    btc = platform.btcBalance,
                ),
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
                balances = CryptoInsightsDetailedBalanceResponse(
                    usd = othersUsdBalance,
                    btc = calculateBtcBalance(othersQuantity, btcPrice, coingeckoCryptoId),
                ),
                allocationPercentage = if (totalUsdBalance == null || othersUsdBalance == null) {
                    null
                } else {
                    insightsSupport.calculateAllocationPercentage(totalUsdBalance, othersUsdBalance)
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
                    btc = btcPrice,
                ),
                valuationStatus = if (usdPrice == null) CryptoValuationStatus.UNAVAILABLE else null,
            ),
            quantity = totalQuantity,
            balances = CryptoInsightsDetailedBalanceResponse(
                usd = totalUsdBalance,
                btc = totalBtcBalance,
            ),
            valuation = insightsSupport.valuationMetadata(if (usdPrice == null) 1 else 0),
            topPlatformsLimit = TOP_INSIGHT_ITEMS_LIMIT,
            platforms = platformInsights,
            others = others,
        )
    }

    private fun calculateBtcBalance(
        quantity: BigDecimal,
        btcPrice: BigDecimal?,
        coingeckoCryptoId: String,
    ): BigDecimal? {
        if (btcPrice == null) return null
        if (coingeckoCryptoId == BITCOIN_COINGECKO_ID) return quantity

        return btcPrice.multiply(quantity).setScale(BTC_BALANCE_SCALE, RoundingMode.HALF_UP)
    }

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

    private fun aggregateCategoryBalance(
        assets: List<PricedAssetAllocation>,
        balanceSelector: (PricedAssetAllocation) -> BigDecimal?,
    ): BigDecimal? {
        if (assets.isEmpty()) return BigDecimal.ZERO

        return assets.mapNotNull(balanceSelector).takeIf { it.isNotEmpty() }?.sumOf { it }
    }
}
