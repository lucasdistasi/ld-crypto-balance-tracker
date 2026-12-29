package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.AssetAllocationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsDetailedBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptosResponse
import com.distasilucas.cryptobalancetracker.service.CryptoInsightsService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import java.math.BigDecimal

class CryptoInsightsControllerTest {

    private val cryptoInsightsServiceMock = mockk<CryptoInsightsService>()
    private val cryptoInsightsController = CryptoInsightsController(cryptoInsightsServiceMock)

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
    fun `should retrieve asset allocation with status 200`() {
        val responseBody = AssetAllocationResponse(assets = emptyList())

        every { cryptoInsightsServiceMock.retrieveAssetAllocation() } returns responseBody

        val response = cryptoInsightsController.retrieveAssetAllocation()

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveAssetAllocation() }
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
            balances = CryptoInsightsDetailedBalanceResponse(
                usd = BigDecimal("25000"),
                btc = BigDecimal("0.5"),
            ),
            platforms = emptyList(),
        )

        every { cryptoInsightsServiceMock.retrieveCryptoInsights(coingeckoCryptoId) } returns responseBody

        val response = cryptoInsightsController.retrieveCryptoInsights(coingeckoCryptoId)

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(response.body).isSameAs(responseBody)
        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveCryptoInsights(coingeckoCryptoId) }
    }
}
