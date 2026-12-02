package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.constants.DATE_BALANCE_RANGE_CACHE
import com.distasilucas.cryptobalancetracker.entity.DateBalanceEntity
import com.distasilucas.cryptobalancetracker.model.DateRange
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
        cacheManager.getCache(DATE_BALANCE_RANGE_CACHE)?.clear()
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
        assertThat(initialResult.balances.last().balance).isEqualTo("150.00")
        verify(exactly = 1) { dateBalanceRepository.findAllByDateInOrderByDateAsc(any()) }

        every { cryptoHoldingRepository.findAll() } returns emptyList()
        justRun { dateBalanceRepository.upsert(any(), today, BigDecimal.ZERO) }

        dateBalanceService.upsertTodayBalance()
        val refreshedResult = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)

        assertThat(refreshedResult.balances.last().balance).isEqualTo("200.00")
        verify(exactly = 2) { dateBalanceRepository.findAllByDateInOrderByDateAsc(any()) }
        verify(exactly = 1) { dateBalanceRepository.upsert(any(), today, BigDecimal.ZERO) }
    }
}
