package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.DateBalanceController
import com.distasilucas.cryptobalancetracker.model.DateRange
import com.distasilucas.cryptobalancetracker.model.response.BalanceSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.DateBalance
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBalanceResponse
import com.distasilucas.cryptobalancetracker.service.DateBalanceService
import com.ninjasquad.springmockk.MockkBean
import io.mockk.checkUnnecessaryStub
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.math.BigDecimal
import java.time.LocalDate

private const val DATE_BALANCES_ENDPOINT = "/v1/insights/dates-balances"
private const val TOTAL_BALANCE_ENDPOINT = "/v1/total-balance"

@ExtendWith(SpringExtension::class)
@WebMvcTest(DateBalanceController::class)
class DateBalanceControllerMvcTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var dateBalanceServiceMock: DateBalanceService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(dateBalanceServiceMock)
        checkUnnecessaryStub(dateBalanceServiceMock)
    }

    @Test
    fun `should return the total balance summary`() {
        val expectedJson = """
            {
              "balance": "320.10",
              "netChange24h": "25.00",
              "percentChange24h": 8.47
            }
        """

        every {
            dateBalanceServiceMock.retrieveBalanceSummary()
        } returns BalanceSummaryResponse("320.10", "25.00", 8.47)

        mockMvc.get(TOTAL_BALANCE_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { dateBalanceServiceMock.retrieveBalanceSummary() }
    }

    @Test
    fun `should return no content when there is no total balance summary`() {
        every { dateBalanceServiceMock.retrieveBalanceSummary() } returns null

        mockMvc.get(TOTAL_BALANCE_ENDPOINT).andExpect {
            status { isNoContent() }
            content { string("") }
        }

        verify(exactly = 1) { dateBalanceServiceMock.retrieveBalanceSummary() }
    }

    @Test
    fun `should default to ONE_WEEK and return historical balances`() {
        val expectedJson = """
            {
              "balances": [
                {
                  "date": "2026-11-25",
                  "balance": "1172.00"
                },
                {
                  "date": "2026-12-02",
                  "balance": "1234.50"
                }
              ],
              "percentageChange": 5.33,
              "absoluteChange": "62.50"
            }
        """
        every {
            dateBalanceServiceMock.retrieveDatesBalance(DateRange.ONE_WEEK)
        } returns historicalBalanceResponse()

        mockMvc.get(DATE_BALANCES_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { dateBalanceServiceMock.retrieveDatesBalance(DateRange.ONE_WEEK) }
    }

    @Test
    fun `should pass an explicit date range to the service`() {
        every {
            dateBalanceServiceMock.retrieveDatesBalance(DateRange.ONE_YEAR)
        } returns historicalBalanceResponse()

        mockMvc.get(DATE_BALANCES_ENDPOINT) {
            param("dateRange", "ONE_YEAR")
        }.andExpect {
            status { isOk() }
        }

        verify(exactly = 1) { dateBalanceServiceMock.retrieveDatesBalance(DateRange.ONE_YEAR) }
    }

    @Test
    fun `should return an empty historical response with status 200 when no history exists`() {
        val expectedJson = """
            {
              "balances": [],
              "percentageChange": 0.0,
              "absoluteChange": "0.00"
            }
        """
        every {
            dateBalanceServiceMock.retrieveDatesBalance(DateRange.ONE_WEEK)
        } returns HistoricalBalanceResponse(
            balances = emptyList(),
            percentageChange = 0.0,
            absoluteChange = "0.00",
        )

        mockMvc.get(DATE_BALANCES_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { dateBalanceServiceMock.retrieveDatesBalance(DateRange.ONE_WEEK) }
    }

    @Test
    fun `should return bad request for an unknown date range`() {
        val detail =
            "Invalid value 'INVALID' for parameter 'dateRange'. Expected one of: " +
                "[LAST_DAY, THREE_DAYS, ONE_WEEK, ONE_MONTH, THREE_MONTHS, SIX_MONTHS, ONE_YEAR, ALL]"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$detail",
              "errors": ["$detail"]
            }
        """

        mockMvc.get(DATE_BALANCES_ENDPOINT) {
            param("dateRange", "INVALID")
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    private fun historicalBalanceResponse() = HistoricalBalanceResponse(
        balances = listOf(
            DateBalance(LocalDate.of(2026, 11, 25), BigDecimal("1172.00")),
            DateBalance(LocalDate.of(2026, 12, 2), BigDecimal("1234.50")),
        ),
        percentageChange = 5.33,
        absoluteChange = "62.50",
    )
}
