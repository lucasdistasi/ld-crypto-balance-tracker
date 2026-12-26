package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformsBalanceInsightsResponse
import com.distasilucas.cryptobalancetracker.service.PlatformInsightsService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import java.math.BigDecimal
import java.util.UUID

class PlatformInsightsControllerTest {

    private val platformInsightsServiceMock = mockk<PlatformInsightsService>()
    private val platformInsightsController = PlatformInsightsController(platformInsightsServiceMock)
    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")

    @Test
    fun `should retrieve platforms distribution with status 200`() {
        val responseBody = PlatformDistributionResponse(
            balances = PlatformDistributionBalanceResponse(usd = BigDecimal.ZERO),
            topPlatformsLimit = 10,
            platforms = emptyList(),
            others = null,
        )

        every { platformInsightsServiceMock.retrievePlatformsDistribution() } returns responseBody

        val response = platformInsightsController.retrievePlatformsDistribution()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { platformInsightsServiceMock.retrievePlatformsDistribution() }
    }

    @Test
    fun `should retrieve platform balance insights with status 200`() {
        val responseBody = PlatformsBalanceInsightsResponse(platforms = emptyList())

        every { platformInsightsServiceMock.retrievePlatformsBalanceInsights() } returns responseBody

        val response = platformInsightsController.retrievePlatformsBalanceInsights()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { platformInsightsServiceMock.retrievePlatformsBalanceInsights() }
    }

    @Test
    fun `should retrieve platform insights by ID with status 200`() {
        val responseBody = PlatformInsightsResponse(
            platformInfo = PlatformInsightsInfoResponse(
                id = platformId,
                name = "BINANCE",
                type = "CEX",
            ),
            balances = PlatformInsightsTotalBalanceResponse(
                usd = BigDecimal("25000"),
                btc = BigDecimal("0.5"),
            ),
            cryptos = emptyList(),
        )

        every { platformInsightsServiceMock.retrievePlatformInsights(platformId) } returns responseBody

        val response = platformInsightsController.retrievePlatformInsights(platformId)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { platformInsightsServiceMock.retrievePlatformInsights(platformId) }
    }
}
