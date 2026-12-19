package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.BALANCE_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.BTC_BALANCE_SCALE
import com.distasilucas.cryptobalancetracker.constants.BTC_DATE_BALANCE_RANGE_CACHE
import com.distasilucas.cryptobalancetracker.constants.DATE_BALANCE_RANGE_CACHE
import com.distasilucas.cryptobalancetracker.constants.INSIGHTS_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.DateBalanceEntity
import com.distasilucas.cryptobalancetracker.model.DateRange
import com.distasilucas.cryptobalancetracker.model.response.BalanceSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.BtcDateBalance
import com.distasilucas.cryptobalancetracker.model.response.DateBalance
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBtcBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.cache.annotation.Caching
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.roundToLong

private const val MIN_REQUIRED_RECORDS = 2

private data class DailyBalances(
    val usd: BigDecimal,
    val btc: BigDecimal?,
)

@Service
class DateBalanceService(
    private val clock: Clock,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
    private val cryptoService: CryptoService,
    private val dateBalanceRepository: DateBalanceRepository,
) {

    private val log = KotlinLogging.logger("DateBalanceService")

    @Cacheable(cacheNames = [BALANCE_SUMMARY_CACHE], unless = "#result == null")
    fun retrieveBalanceSummary(): BalanceSummaryResponse? {
        log.debug { "Retrieving daily balance summary" }

        val today = LocalDate.now(clock)
        val todayEntity = dateBalanceRepository.findByDate(today)
        val currentHoldings = if (todayEntity == null) cryptoHoldingRepository.findAll().toList() else null

        if (todayEntity == null && currentHoldings.isNullOrEmpty()) {
            log.debug { "No current balance or holdings found" }
            return null
        }

        val todayBalance = todayEntity?.balance ?: calculateUsdBalance(currentHoldings.orEmpty())
        val yesterdayBalance = dateBalanceRepository.findByDate(today.minusDays(1))?.balance

        val [netChange, percentChange] = if (yesterdayBalance == null) {
            calculateChangeWithoutYesterday(todayBalance)
        } else {
            val netChange = todayBalance.subtract(yesterdayBalance)
            netChange to calculatePercentageChange(todayBalance, yesterdayBalance)
        }

        return BalanceSummaryResponse(todayBalance, netChange, percentChange)
    }

    @Cacheable(cacheNames = [DATE_BALANCE_RANGE_CACHE], key = "#dateRange", sync = true)
    fun retrieveDatesBalance(dateRange: DateRange): HistoricalBalanceResponse {
        log.debug { "Retrieving dates balance for DateRange $dateRange" }

        val datesBalance = retrieveDates(dateRange)
        if (datesBalance.isEmpty()) {
            return HistoricalBalanceResponse(emptyList(), BigDecimal.ZERO, BigDecimal.ZERO)
        }

        val oldest = datesBalance.first()
        val newest = datesBalance.last()

        return HistoricalBalanceResponse(
            balances = datesBalance.map { DateBalance(it.date, it.balance) },
            percentageChange = calculatePercentageChange(newest.balance, oldest.balance),
            absoluteChange = newest.balance.subtract(oldest.balance),
        )
    }

    @Cacheable(cacheNames = [BTC_DATE_BALANCE_RANGE_CACHE], key = "#dateRange", sync = true)
    fun retrieveBtcDatesBalance(dateRange: DateRange): HistoricalBtcBalanceResponse {
        log.debug { "Retrieving BTC dates balance for DateRange $dateRange" }

        val datesBalance = retrieveDates(dateRange)
        val balances = datesBalance.map { BtcDateBalance(it.date, it.btcBalance) }
        val unavailableDates = balances.filter { it.balance == null }.map(BtcDateBalance::date)

        if (unavailableDates.isNotEmpty()) {
            log.info { "BTC balance is unavailable for sampled dates $unavailableDates in DateRange $dateRange" }
        }

        val valuedBalances = balances.mapNotNull { balance -> balance.balance?.let { balance.date to it } }
        val absoluteChange: BigDecimal?
        val percentageChange: Double?

        if (valuedBalances.size < MIN_REQUIRED_RECORDS) {
            absoluteChange = null
            percentageChange = null
        } else {
            val oldestBalance = valuedBalances.first().second
            val newestBalance = valuedBalances.last().second
            absoluteChange = newestBalance.subtract(oldestBalance)
            percentageChange = calculatePercentageChange(newestBalance, oldestBalance).toDouble()
        }

        return HistoricalBtcBalanceResponse(
            balances = balances,
            percentageChange = percentageChange,
            absoluteChange = absoluteChange,
        )
    }

    @Caching(
        evict = [
            CacheEvict(cacheNames = [BALANCE_SUMMARY_CACHE], allEntries = true),
            CacheEvict(cacheNames = [DATE_BALANCE_RANGE_CACHE], allEntries = true),
            CacheEvict(cacheNames = [BTC_DATE_BALANCE_RANGE_CACHE], allEntries = true),
            CacheEvict(cacheNames = [INSIGHTS_SUMMARY_CACHE], allEntries = true),
        ],
    )
    fun upsertTodayBalance() {
        val today = LocalDate.now(clock)
        val holdings = cryptoHoldingRepository.findAll().toList()
        val balances = calculateBalances(holdings)

        dateBalanceRepository.upsert(UUID.randomUUID(), today, balances.usd, balances.btc)
        log.debug { "Upserted daily balance for $today: usd=${balances.usd}, btc=${balances.btc}" }
    }

    private fun calculateChangeWithoutYesterday(todayBalance: BigDecimal): Pair<BigDecimal, BigDecimal> =
        if (todayBalance.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO to BigDecimal.ZERO
        } else {
            todayBalance to BigDecimal("100.00")
        }

    private fun calculatePercentageChange(newBalance: BigDecimal, oldBalance: BigDecimal): BigDecimal {
        if (oldBalance.compareTo(BigDecimal.ZERO) == 0) {
            return if (newBalance.compareTo(BigDecimal.ZERO) == 0) {
                BigDecimal.ZERO
            } else {
                BigDecimal("100.00")
            }
        }

        return newBalance.subtract(oldBalance)
            .multiply(BigDecimal.valueOf(100))
            .divide(oldBalance, 2, RoundingMode.HALF_UP)
    }

    private fun retrieveDates(dateRange: DateRange): List<DateBalanceEntity> {
        val from: LocalDate
        val to: LocalDate

        if (dateRange == DateRange.ALL) {
            val earliest = dateBalanceRepository.findFirstByOrderByDateAsc()?.date
            val latest = dateBalanceRepository.findFirstByOrderByDateDesc()?.date

            if (earliest == null || latest == null || earliest == latest) {
                log.info { "Not enough data for ALL range. Skipping results" }
                return emptyList()
            }

            from = earliest
            to = latest
        } else {
            to = LocalDate.now(clock)
            from = to.minusDays(dateRange.days!!.toLong())
        }

        val sampleDates = generateSampleDates(from, to, dateRange.targetPoints)
        val records = dateBalanceRepository.findAllByDateInOrderByDateAsc(sampleDates)

        if (records.size < MIN_REQUIRED_RECORDS) {
            log.info { "Less than $MIN_REQUIRED_RECORDS records found for range $dateRange. Skipping results" }
            return emptyList()
        }

        return records
    }

    private fun calculateBalances(holdings: List<CryptoHoldingEntity>): DailyBalances {
        if (holdings.isEmpty()) {
            return DailyBalances(BigDecimal.ZERO, BigDecimal.ZERO)
        }

        val coinGeckoIds = holdings.map { it.coinGeckoId }.toSet()
        val cryptosById = retrieveCryptosById(coinGeckoIds)
        var usdBalance = BigDecimal.ZERO
        var btcBalance = BigDecimal.ZERO
        var hasValidBtcPrice = false
        val missingBtcPriceIds = mutableSetOf<String>()

        for (holding in holdings) {
            val crypto = cryptosById[holding.coinGeckoId]
            if (crypto == null) {
                missingBtcPriceIds += holding.coinGeckoId
                continue
            }

            usdBalance += holding.holding.multiply(crypto.price.usd)

            val btcPrice = crypto.price.btc?.takeIf { it > BigDecimal.ZERO }
            if (btcPrice == null) {
                missingBtcPriceIds += holding.coinGeckoId
            } else {
                btcBalance += holding.holding.multiply(btcPrice)
                hasValidBtcPrice = true
            }
        }

        if (missingBtcPriceIds.isNotEmpty()) {
            log.warn {
                val outcome = if (hasValidBtcPrice) {
                    "Including only holdings with valid BTC prices"
                } else {
                    "No valid BTC prices are available. Saving a null BTC balance"
                }
                "Daily BTC balance is incomplete: positive BTC prices are missing for $missingBtcPriceIds. $outcome"
            }
        }

        val availableBtcBalance = btcBalance
            .takeIf { hasValidBtcPrice }
            ?.setScale(BTC_BALANCE_SCALE, RoundingMode.HALF_UP)

        return DailyBalances(usd = usdBalance, btc = availableBtcBalance)
    }

    private fun retrieveCryptosById(coinGeckoIds: Set<String>) =
        cryptoService.retrieveAllByIds(coinGeckoIds)
            .associateBy { it.coingeckoId }
            .also { cryptosById ->
                val missingCryptoIds = coinGeckoIds - cryptosById.keys
                if (missingCryptoIds.isNotEmpty()) {
                    log.warn {
                        "Unable to calculate complete daily USD balance: crypto data missing for $missingCryptoIds " +
                            "omitting those holdings from the balance"
                    }
                }
            }

    private fun calculateUsdBalance(holdings: List<CryptoHoldingEntity>): BigDecimal {
        if (holdings.isEmpty()) {
            return BigDecimal.ZERO
        }

        val coinGeckoIds = holdings.map { it.coinGeckoId }.toSet()
        val cryptosById = retrieveCryptosById(coinGeckoIds)

        return holdings.fold(BigDecimal.ZERO) { total, holding ->
            val crypto = cryptosById[holding.coinGeckoId] ?: return@fold total
            total + holding.holding.multiply(crypto.price.usd)
        }
    }

    private fun generateSampleDates(
        from: LocalDate,
        to: LocalDate,
        points: Int,
    ): List<LocalDate> {
        if (points <= 1) {
            return listOf(from)
        }

        val totalDays = ChronoUnit.DAYS.between(from, to)
        val dates = linkedSetOf<LocalDate>()

        for (index in 0 until points) {
            val offset = (index.toDouble() * totalDays / (points - 1)).roundToLong()
            dates.add(from.plusDays(offset))
        }

        return dates.toList()
    }
}
