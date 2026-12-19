package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.DateRange
import com.distasilucas.cryptobalancetracker.model.response.BalanceSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.BtcDateBalance
import com.distasilucas.cryptobalancetracker.model.response.DateBalance
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBtcBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBalanceResponse
import com.distasilucas.cryptobalancetracker.service.DateBalanceService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.ResponseEntity
import java.math.BigDecimal
import java.time.LocalDate

class DateBalanceControllerTest {

    private val dateBalanceServiceMock = mockk<DateBalanceService>()
    private val dateBalanceController = DateBalanceController(dateBalanceServiceMock)

    @Test
    fun `should return the balance summary when available`() {
        val expected = BalanceSummaryResponse(
            balance = BigDecimal("320.1"),
            netChange24h = BigDecimal("25"),
            percentChange24h = 8.47,
        )

        every { dateBalanceServiceMock.retrieveBalanceSummary() } returns expected

        val response = dateBalanceController.retrieveBalanceSummary()

        assertThat(response).isEqualTo(ResponseEntity.ok(expected))
        verify(exactly = 1) { dateBalanceServiceMock.retrieveBalanceSummary() }
    }

    @Test
    fun `should return no content when there is no balance summary`() {
        every { dateBalanceServiceMock.retrieveBalanceSummary() } returns null

        val response = dateBalanceController.retrieveBalanceSummary()

        assertThat(response).isEqualTo(ResponseEntity.noContent().build<BalanceSummaryResponse>())
        verify(exactly = 1) { dateBalanceServiceMock.retrieveBalanceSummary() }
    }

    @Test
    fun `should return the historical balance response for the requested range`() {
        val dateRange = DateRange.ONE_WEEK
        val expected = HistoricalBalanceResponse(
            balances = listOf(
                DateBalance(LocalDate.of(2026, 11, 25), BigDecimal("1172.00")),
                DateBalance(LocalDate.of(2026, 12, 2), BigDecimal("1234.50")),
            ),
            percentageChange = 5.33,
            absoluteChange = BigDecimal("62.5"),
        )

        every { dateBalanceServiceMock.retrieveDatesBalance(dateRange) } returns expected

        val response = dateBalanceController.retrieveDatesBalance(dateRange)

        assertThat(response).isEqualTo(ResponseEntity.ok(expected))
        verify(exactly = 1) { dateBalanceServiceMock.retrieveDatesBalance(dateRange) }
    }

    @Test
    fun `should return the historical BTC balance response for the requested range`() {
        val dateRange = DateRange.ONE_WEEK
        val expected = HistoricalBtcBalanceResponse(
            balances = listOf(
                BtcDateBalance(LocalDate.of(2026, 11, 25), BigDecimal("0.0035")),
                BtcDateBalance(LocalDate.of(2026, 11, 29), null),
                BtcDateBalance(LocalDate.of(2026, 12, 2), BigDecimal("0.004")),
            ),
            percentageChange = 14.29,
            absoluteChange = BigDecimal("0.0005"),
        )

        every { dateBalanceServiceMock.retrieveBtcDatesBalance(dateRange) } returns expected

        val response = dateBalanceController.retrieveBtcDatesBalance(dateRange)

        assertThat(response).isEqualTo(ResponseEntity.ok(expected))
        verify(exactly = 1) { dateBalanceServiceMock.retrieveBtcDatesBalance(dateRange) }
    }
}
