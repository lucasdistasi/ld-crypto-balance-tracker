package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.BALANCE_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.DATE_BALANCE_RANGE_CACHE
import com.distasilucas.cryptobalancetracker.constants.INSIGHTS_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.DateBalanceEntity
import com.distasilucas.cryptobalancetracker.model.DateRange
import com.distasilucas.cryptobalancetracker.model.response.BalanceSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.DateBalance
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

        val todayBalance = todayEntity?.balance ?: calculateBalance(currentHoldings.orEmpty())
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
            return emptyHistoricalBalanceResponse()
        }

        val oldest = datesBalance.first()
        val newest = datesBalance.last()

        return HistoricalBalanceResponse(
            balances = datesBalance.map { DateBalance(it.date, it.balance) },
            percentageChange = calculatePercentageChange(newest.balance, oldest.balance),
            absoluteChange = newest.balance.subtract(oldest.balance),
        )
    }

    @Caching(
        evict = [
            CacheEvict(cacheNames = [BALANCE_SUMMARY_CACHE], allEntries = true),
            CacheEvict(cacheNames = [DATE_BALANCE_RANGE_CACHE], allEntries = true),
            CacheEvict(cacheNames = [INSIGHTS_SUMMARY_CACHE], allEntries = true),
        ],
    )
    fun upsertTodayBalance() {
        val today = LocalDate.now(clock)
        val holdings = cryptoHoldingRepository.findAll().toList()
        val balance = calculateBalance(holdings)

        dateBalanceRepository.upsert(UUID.randomUUID(), today, balance)
        log.debug { "Upserted daily balance for $today: $balance" }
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

    private fun calculateChangeWithoutYesterday(todayBalance: BigDecimal): Pair<BigDecimal, BigDecimal> =
        if (todayBalance.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal.ZERO to BigDecimal.ZERO
        } else {
            todayBalance to BigDecimal("100.00")
        }

    private fun emptyHistoricalBalanceResponse() = HistoricalBalanceResponse(
        balances = emptyList(),
        percentageChange = BigDecimal.ZERO,
        absoluteChange = BigDecimal.ZERO,
    )

    private fun calculateBalance(holdings: List<CryptoHoldingEntity>): BigDecimal {
        if (holdings.isEmpty()) {
            return BigDecimal.ZERO
        }

        val coinGeckoIds = holdings.map { it.coinGeckoId }.toSet()
        val cryptosById = cryptoService.retrieveAllByIds(coinGeckoIds).associateBy { it.coingeckoId }
        val missingCryptoIds = coinGeckoIds - cryptosById.keys

        if (missingCryptoIds.isNotEmpty()) {
            log.warn {
                "Unable to calculate complete daily balance: prices missing for $missingCryptoIds; " +
                    "omitting those holdings from the saved balance"
            }
        }

        return holdings.fold(BigDecimal.ZERO) { total, holding ->
            val crypto = cryptosById[holding.coinGeckoId] ?: return@fold total
            val price = crypto.price.toBigDecimalOrNull()
                ?: throw IllegalStateException(
                    "Unable to calculate daily balance: invalid price for ${holding.coinGeckoId}",
                )

            total + holding.holding.multiply(price)
        }
    }
}
