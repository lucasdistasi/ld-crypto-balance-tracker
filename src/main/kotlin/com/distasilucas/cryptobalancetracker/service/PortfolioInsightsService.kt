package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.BTC_BALANCE_SCALE
import com.distasilucas.cryptobalancetracker.constants.INSIGHTS_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.TopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryBalancesResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryChange24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryCurrencyChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryPercentageChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformerResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Clock
import java.time.LocalDate

private data class CurrentPortfolioBalances(
    val usd: BigDecimal?,
    val btc: BigDecimal?,
)

@Service
class PortfolioInsightsService(
    private val clock: Clock,
    private val cryptoService: CryptoService,
    private val dateBalanceRepository: DateBalanceRepository,
    private val cryptoInsightsSupport: CryptoInsightsSupport,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
) {

    private val log = KotlinLogging.logger("PortfolioInsightsService")

    @Cacheable(cacheNames = [INSIGHTS_SUMMARY_CACHE], sync = true)
    fun retrieveInsightsSummary(): InsightsSummaryResponse {
        log.debug { "Retrieving portfolio insights summary" }

        val holdings = cryptoHoldingRepository.findAll().toList()
        val holdingsByCryptoId = cryptoInsightsSupport.positiveHoldings(holdings, "portfolio summary")
            .groupBy(CryptoHoldingEntity::coinGeckoId)
        val cryptoIds = holdingsByCryptoId.keys
        val pricing = if (cryptoIds.isEmpty()) {
            CryptoPricingResult(
                cryptosById = emptyMap(),
                usdPricesByCryptoId = emptyMap(),
                unpricedCryptoIds = emptySet(),
            )
        } else {
            cryptoInsightsSupport.retrieveCryptoPricing(cryptoIds, "portfolio summary")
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
            valuation = cryptoInsightsSupport.valuationMetadata(pricing.unpricedCryptoIds.size),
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
}
