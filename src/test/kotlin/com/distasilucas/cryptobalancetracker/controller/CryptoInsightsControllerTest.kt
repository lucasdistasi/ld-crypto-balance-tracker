package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformsBalanceInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptosResponse
import com.distasilucas.cryptobalancetracker.service.CryptoInsightsService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import java.math.BigDecimal
import java.util.UUID

class CryptoInsightsControllerTest {

    private val cryptoInsightsServiceMock = mockk<CryptoInsightsService>()
    private val cryptoInsightsController = CryptoInsightsController(cryptoInsightsServiceMock)

    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")

    @Test
    fun `should retrieve top cryptos with status 200`() {
        val responseBody = TopCryptosResponse(cryptos = emptyList())

        every { cryptoInsightsServiceMock.retrieveTopCryptos() } returns responseBody

        val response = cryptoInsightsController.retrieveTopCryptos()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveTopCryptos() }
    }

    @Test
    fun `should retrieve all crypto insights with status 200`() {
        val responseBody = AllCryptoInsightsResponse(
            balances = CryptoInsightsBalanceResponse(usd = BigDecimal.ZERO),
            cryptos = emptyList(),
        )

        every { cryptoInsightsServiceMock.retrieveAllCryptoInsights() } returns responseBody

        val response = cryptoInsightsController.retrieveAllCryptoInsights()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveAllCryptoInsights() }
    }

    @Test
    fun `should retrieve crypto distribution with status 200`() {
        val responseBody = CryptoDistributionResponse(
            balances = CryptoDistributionBalanceResponse(usd = BigDecimal.ZERO),
            topCryptosLimit = 10,
            cryptos = emptyList(),
            others = null,
        )

        every { cryptoInsightsServiceMock.retrieveCryptoDistribution() } returns responseBody

        val response = cryptoInsightsController.retrieveCryptoDistribution()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveCryptoDistribution() }
    }

    @Test
    fun `should retrieve platforms distribution with status 200`() {
        val responseBody = PlatformDistributionResponse(
            balances = PlatformDistributionBalanceResponse(usd = BigDecimal.ZERO),
            topPlatformsLimit = 10,
            platforms = emptyList(),
            others = null,
        )

        every { cryptoInsightsServiceMock.retrievePlatformsDistribution() } returns responseBody

        val response = cryptoInsightsController.retrievePlatformsDistribution()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { cryptoInsightsServiceMock.retrievePlatformsDistribution() }
    }

    @Test
    fun `should retrieve platform balance insights with status 200`() {
        val responseBody = PlatformsBalanceInsightsResponse(platforms = emptyList())

        every { cryptoInsightsServiceMock.retrievePlatformsBalanceInsights() } returns responseBody

        val response = cryptoInsightsController.retrievePlatformsBalanceInsights()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { cryptoInsightsServiceMock.retrievePlatformsBalanceInsights() }
    }

    @Test
    fun `should retrieve crypto changes with status 200`() {
        val responseBody = CryptoChangesResponse(cryptos = emptyList())

        every { cryptoInsightsServiceMock.retrieveCryptoChanges() } returns responseBody

        val response = cryptoInsightsController.retrieveCryptoChanges()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveCryptoChanges() }
    }

    @Test
    fun `should retrieve crypto insights by ID with status 200`() {
        val coingeckoCryptoId = "bitcoin"
        val responseBody = CryptoInsightsResponse(
            cryptoInfo = CryptoInsightsInfoResponse(
                coingeckoId = coingeckoCryptoId,
                name = "Bitcoin",
                symbol = "BTC",
                image = null,
                price = CryptoInsightsPriceResponse(usd = BigDecimal("50000")),
            ),
            quantity = BigDecimal("0.5"),
            balances = CryptoInsightsBalanceResponse(usd = BigDecimal("25000")),
            platforms = emptyList(),
        )

        every { cryptoInsightsServiceMock.retrieveCryptoInsights(coingeckoCryptoId) } returns responseBody

        val response = cryptoInsightsController.retrieveCryptoInsights(coingeckoCryptoId)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveCryptoInsights(coingeckoCryptoId) }
    }

    @Test
    fun `should retrieve platform insights by ID with status 200`() {
        val responseBody = PlatformInsightsResponse(
            platformInfo = PlatformInsightsInfoResponse(
                id = platformId,
                name = "BINANCE",
                type = "CEX",
            ),
            balances = PlatformInsightsBalanceResponse(usd = BigDecimal("25000")),
            cryptos = emptyList(),
        )

        every { cryptoInsightsServiceMock.retrievePlatformInsights(platformId) } returns responseBody

        val response = cryptoInsightsController.retrievePlatformInsights(platformId)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { cryptoInsightsServiceMock.retrievePlatformInsights(platformId) }
    }
}
