package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryBalancesResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryChange24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.service.PortfolioInsightsService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import java.math.BigDecimal

class PortfolioInsightsControllerTest {

    private val portfolioInsightsServiceMock = mockk<PortfolioInsightsService>()
    private val portfolioInsightsController = PortfolioInsightsController(portfolioInsightsServiceMock)

    @Test
    fun `should retrieve portfolio insights summary with status 200`() {
        val responseBody = InsightsSummaryResponse(
            balances = SummaryBalancesResponse(
                total = SummaryTotalBalanceResponse(usd = BigDecimal.ZERO),
                liquidity = BigDecimal.ZERO,
            ),
            change24h = SummaryChange24hResponse(usd = null),
            topPerformers24h = SummaryTopPerformers24hResponse(best = null, worst = null),
        )

        every { portfolioInsightsServiceMock.retrieveInsightsSummary() } returns responseBody

        val response = portfolioInsightsController.retrieveInsightsSummary()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { portfolioInsightsServiceMock.retrieveInsightsSummary() }
    }
}
