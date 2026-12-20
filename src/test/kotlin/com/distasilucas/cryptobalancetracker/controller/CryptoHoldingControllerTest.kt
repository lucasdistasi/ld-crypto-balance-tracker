package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.CryptoHoldingDetails
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHolding
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHoldings
import com.distasilucas.cryptobalancetracker.model.StablecoinHolding
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingResponse
import com.distasilucas.cryptobalancetracker.model.response.TransactionHoldingResponse
import com.distasilucas.cryptobalancetracker.model.response.TransactionHoldingsResponse
import com.distasilucas.cryptobalancetracker.service.CryptoHoldingService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import java.math.BigDecimal
import java.util.UUID

class CryptoHoldingControllerTest {

    private val cryptoHoldingServiceMock = mockk<CryptoHoldingService>()
    private val cryptoHoldingController = CryptoHoldingController(cryptoHoldingServiceMock)

    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
    private val holdingId = UUID.fromString("223e4567-e89b-12d3-a456-426614174000")

    @Test
    fun `should return holding details with status 200`() {
        val holding = CryptoHoldingDetails(
            id = holdingId,
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            cryptoName = "Bitcoin",
            cryptoTicker = "BTC",
            cryptoImage = "https://example.com/bitcoin.png",
            holding = BigDecimal("0.5"),
            platformName = "BINANCE",
        )

        every { cryptoHoldingServiceMock.getHoldingById(holdingId) } returns holding

        val responseEntity = cryptoHoldingController.getHoldingById(holdingId)

        assertThat(responseEntity.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(responseEntity.body)
            .usingRecursiveComparison()
            .isEqualTo(holding)
        verify(exactly = 1) { cryptoHoldingServiceMock.getHoldingById(holdingId) }
    }

    @Test
    fun `should return sellable and stablecoin holdings in separate lists`() {
        val sellableHolding = CryptoTransactionHolding(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            name = "Bitcoin",
            ticker = "BTC",
            holding = BigDecimal("0.5"),
            image = "https://example.com/bitcoin.png",
        )
        val stablecoinHolding = CryptoTransactionHolding(
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            name = "Tether",
            ticker = "USDT",
            holding = BigDecimal("100"),
            image = "https://example.com/tether.png",
        )
        val expectedResponse = TransactionHoldingsResponse(
            sellableHoldings = listOf(
                TransactionHoldingResponse(
                    coinGeckoId = "bitcoin",
                    coinMarketCapId = 1L,
                    name = "Bitcoin",
                    ticker = "BTC",
                    image = "https://example.com/bitcoin.png",
                    holding = BigDecimal("0.5"),
                )
            ),
            stablecoinHoldings = listOf(
                TransactionHoldingResponse(
                    coinGeckoId = "tether",
                    coinMarketCapId = 825L,
                    name = "Tether",
                    ticker = "USDT",
                    image = "https://example.com/tether.png",
                    holding = BigDecimal("100"),
                )
            ),
        )

        every {
            cryptoHoldingServiceMock.getTransactionHoldings(platformId)
        } returns CryptoTransactionHoldings(listOf(sellableHolding), listOf(stablecoinHolding))

        val responseEntity = cryptoHoldingController.getTransactionHoldings(platformId)

        assertThat(responseEntity)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.ok(expectedResponse))
        verify(exactly = 1) { cryptoHoldingServiceMock.getTransactionHoldings(platformId) }
    }

    @Test
    fun `should set stablecoin holding and return 200 with body`() {
        val request = StablecoinHoldingRequest(
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            quantity = BigDecimal("100.0"),
            platformId = platformId,
        )
        val command = UpsertStablecoinHoldingCommand(
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            quantity = BigDecimal("100.0"),
            platformId = platformId,
        )
        val holding = StablecoinHolding(
            id = holdingId,
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            holding = BigDecimal("100.0"),
            platformId = platformId,
        )
        val expectedResponse = CryptoHoldingResponse(
            id = holdingId,
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            holding = BigDecimal("100.0"),
            platformId = platformId,
        )

        every { cryptoHoldingServiceMock.upsertStablecoinHolding(command) } returns holding

        val responseEntity = cryptoHoldingController.upsertStablecoinHolding(request)

        assertThat(responseEntity)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.status(HttpStatus.OK).body(expectedResponse))
    }
}
