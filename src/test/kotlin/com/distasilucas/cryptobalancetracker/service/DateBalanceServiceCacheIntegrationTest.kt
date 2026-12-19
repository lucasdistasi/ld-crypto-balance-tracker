package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.constants.BALANCE_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.BTC_DATE_BALANCE_RANGE_CACHE
import com.distasilucas.cryptobalancetracker.constants.DATE_BALANCE_RANGE_CACHE
import com.distasilucas.cryptobalancetracker.entity.DateBalanceEntity
import com.distasilucas.cryptobalancetracker.model.DateRange
import com.distasilucas.cryptobalancetracker.model.response.BtcDateBalance
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBtcBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.justRun
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate

class DateBalanceServiceCacheIntegrationTest : AbstractIntegrationTest() {

    @Autowired
    private lateinit var dateBalanceService: DateBalanceService

    @Autowired
    private lateinit var cacheManager: CacheManager

    @Autowired
    private lateinit var clock: Clock

    @MockkBean
    private lateinit var cryptoHoldingRepository: CryptoHoldingRepository

    @MockkBean
    private lateinit var dateBalanceRepository: DateBalanceRepository

    @AfterEach
    fun clearCache() {
        cacheManager.getCache(BALANCE_SUMMARY_CACHE)?.clear()
        cacheManager.getCache(DATE_BALANCE_RANGE_CACHE)?.clear()
        cacheManager.getCache(BTC_DATE_BALANCE_RANGE_CACHE)?.clear()
    }

    @Test
    fun `should not cache a missing balance summary`() {
        val today = LocalDate.now(clock)

        every { dateBalanceRepository.findByDate(today) } returns null
        every { cryptoHoldingRepository.findAll() } returns emptyList()

        assertThat(dateBalanceService.retrieveBalanceSummary()).isNull()
        assertThat(dateBalanceService.retrieveBalanceSummary()).isNull()
        verify(exactly = 2) { dateBalanceRepository.findByDate(today) }
        verify(exactly = 2) { cryptoHoldingRepository.findAll() }
    }

    @Test
    fun `should cache balance summary and evict it when today's balance is upserted`() {
        val today = LocalDate.now(clock)
        val yesterday = today.minusDays(1)
        val initialTodayBalance = DateBalanceEntity(date = today, balance = BigDecimal("100"))
        val updatedTodayBalance = DateBalanceEntity(date = today, balance = BigDecimal("200"))
        val yesterdayBalance = DateBalanceEntity(date = yesterday, balance = BigDecimal("50"))

        every { dateBalanceRepository.findByDate(today) } returnsMany listOf(initialTodayBalance, updatedTodayBalance)
        every { dateBalanceRepository.findByDate(yesterday) } returns yesterdayBalance

        val initialResult = requireNotNull(dateBalanceService.retrieveBalanceSummary())
        val cachedResult = requireNotNull(dateBalanceService.retrieveBalanceSummary())

        assertThat(cachedResult).isEqualTo(initialResult)
        assertThat(initialResult.balance).isEqualTo("100")
        verify(exactly = 1) { dateBalanceRepository.findByDate(today) }
        verify(exactly = 1) { dateBalanceRepository.findByDate(yesterday) }

        every { cryptoHoldingRepository.findAll() } returns emptyList()
        justRun { dateBalanceRepository.upsert(any(), today, BigDecimal.ZERO, BigDecimal.ZERO) }

        dateBalanceService.upsertTodayBalance()
        val refreshedResult = requireNotNull(dateBalanceService.retrieveBalanceSummary())

        assertThat(refreshedResult.balance).isEqualTo("200")
        assertThat(refreshedResult.netChange24h).isEqualTo("150")
        verify(exactly = 2) { dateBalanceRepository.findByDate(today) }
        verify(exactly = 2) { dateBalanceRepository.findByDate(yesterday) }
    }

    @Test
    fun `should cache historical balances and evict them when today's balance is upserted`() {
        val today = LocalDate.now(clock)
        val previousDayBalance = DateBalanceEntity(date = today.minusDays(1), balance = BigDecimal("100"))
        val initialTodayBalance = DateBalanceEntity(date = today, balance = BigDecimal("150"))
        val updatedTodayBalance = DateBalanceEntity(date = today, balance = BigDecimal("200"))

        every {
            dateBalanceRepository.findAllByDateInOrderByDateAsc(any())
        } returnsMany listOf(
            listOf(previousDayBalance, initialTodayBalance),
            listOf(previousDayBalance, updatedTodayBalance),
        )

        val initialResult = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)
        val cachedResult = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)

        assertThat(cachedResult).isEqualTo(initialResult)
        assertThat(initialResult.balances.last().balance).isEqualTo("150")
        verify(exactly = 1) { dateBalanceRepository.findAllByDateInOrderByDateAsc(any()) }

        every { cryptoHoldingRepository.findAll() } returns emptyList()
        justRun { dateBalanceRepository.upsert(any(), today, BigDecimal.ZERO, BigDecimal.ZERO) }

        dateBalanceService.upsertTodayBalance()
        val refreshedResult = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)

        assertThat(refreshedResult.balances.last().balance).isEqualTo("200")
        verify(exactly = 2) { dateBalanceRepository.findAllByDateInOrderByDateAsc(any()) }
        verify(exactly = 1) { dateBalanceRepository.upsert(any(), today, BigDecimal.ZERO, BigDecimal.ZERO) }
    }

    @Test
    fun `should cache BTC history separately and evict both currency histories on upsert`() {
        val today = LocalDate.now(clock)
        val yesterday = today.minusDays(1)
        val initialBalances = listOf(
            DateBalanceEntity(date = yesterday, balance = BigDecimal("100"), btcBalance = BigDecimal("0.01")),
            DateBalanceEntity(date = today, balance = BigDecimal("150"), btcBalance = BigDecimal("0.015")),
        )
        val updatedBalances = listOf(
            DateBalanceEntity(date = yesterday, balance = BigDecimal("200"), btcBalance = BigDecimal("0.02")),
            DateBalanceEntity(date = today, balance = BigDecimal("300"), btcBalance = BigDecimal("0.03")),
        )

        every {
            dateBalanceRepository.findAllByDateInOrderByDateAsc(any())
        } returnsMany listOf(initialBalances, initialBalances, updatedBalances, updatedBalances)

        val initialUsdHistory = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)
        val initialBtcHistory = dateBalanceService.retrieveBtcDatesBalance(DateRange.LAST_DAY)

        assertThat(dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)).isEqualTo(initialUsdHistory)
        assertThat(dateBalanceService.retrieveBtcDatesBalance(DateRange.LAST_DAY)).isEqualTo(initialBtcHistory)
        assertThat(initialBtcHistory).isEqualTo(
            HistoricalBtcBalanceResponse(
                balances = listOf(
                    BtcDateBalance(yesterday, BigDecimal("0.01")),
                    BtcDateBalance(today, BigDecimal("0.015")),
                ),
                percentageChange = 50.0,
                absoluteChange = BigDecimal("0.005"),
            ),
        )
        verify(exactly = 2) { dateBalanceRepository.findAllByDateInOrderByDateAsc(any()) }

        every { cryptoHoldingRepository.findAll() } returns emptyList()
        justRun { dateBalanceRepository.upsert(any(), today, BigDecimal.ZERO, BigDecimal.ZERO) }
        dateBalanceService.upsertTodayBalance()

        assertThat(dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY).absoluteChange)
            .isEqualTo("100")
        assertThat(dateBalanceService.retrieveBtcDatesBalance(DateRange.LAST_DAY).absoluteChange)
            .isEqualTo("0.01")
        verify(exactly = 4) { dateBalanceRepository.findAllByDateInOrderByDateAsc(any()) }
    }
}
