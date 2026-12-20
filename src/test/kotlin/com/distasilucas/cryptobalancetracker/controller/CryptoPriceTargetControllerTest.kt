package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.CryptoPriceTarget
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTargetCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetCurrentPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetValueResponse
import com.distasilucas.cryptobalancetracker.model.response.PageCryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.service.CryptoPriceTargetService
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import java.math.BigDecimal
import java.util.UUID

class CryptoPriceTargetControllerTest {

    private val cryptoPriceTargetServiceMock = mockk<CryptoPriceTargetService>()
    private val cryptoPriceTargetController = CryptoPriceTargetController(cryptoPriceTargetServiceMock)

    private val targetId = UUID.fromString("8c2c82e3-1d07-4d6c-bd78-071e265c5c3c")

    @Test
    fun `should return paginated price targets with status 200`() {
        val pageable = PageRequest.of(
            2,
            5,
            Sort.by(Sort.Direction.ASC, "coinGeckoId", "targetPrice"),
        )
        val page = PageCryptoPriceTargetResponse(
            page = 2,
            totalPages = 4,
            totalElements = 19,
            currentPageSize = 5,
            hasNextPage = true,
            hasPreviousPage = true,
            content = emptyList(),
        )

        every { cryptoPriceTargetServiceMock.getPriceTargets(pageable) } returns page

        val response = cryptoPriceTargetController.getPriceTargets(page = 2, size = 5)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.ok(page))
        verify(exactly = 1) { cryptoPriceTargetServiceMock.getPriceTargets(pageable) }
    }

    @Test
    fun `should save a price target and return status 201`() {
        val request = CreateCryptoPriceTargetRequest(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            targetPrice = "100000.00",
        )
        val command = CreateCryptoPriceTargetCommand(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            targetPrice = BigDecimal("100000.00"),
        )
        val target = CryptoPriceTarget(
            id = targetId,
            crypto = CryptoPriceTargetCrypto(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetPrice = BigDecimal("100000.00"),
            currentPriceUsd = BigDecimal("5"),
            changeToTargetUsd = BigDecimal("99995"),
            changeToTargetPercentage = 1999900.0,
            usdPriceAvailable = true,
        )
        val response = CryptoPriceTargetResponse(
            id = targetId,
            crypto = CryptoPriceTargetCryptoResponse(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
                price = CryptoPriceTargetCurrentPriceResponse(BigDecimal("5")),
            ),
            targetPrice = CryptoPriceTargetValueResponse(BigDecimal("100000.00")),
            changeToTarget = CryptoPriceTargetChangeResponse(BigDecimal("99995"), 1999900.0),
        )

        every { cryptoPriceTargetServiceMock.savePriceTarget(command) } returns target

        val result = cryptoPriceTargetController.savePriceTarget(request)

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.status(HttpStatus.CREATED).body(response))
        verify(exactly = 1) { cryptoPriceTargetServiceMock.savePriceTarget(command) }
    }

    @Test
    fun `should retrieve a price target and return status 200`() {
        val target = CryptoPriceTarget(
            id = targetId,
            crypto = CryptoPriceTargetCrypto(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetPrice = BigDecimal("100000"),
            currentPriceUsd = BigDecimal("95000"),
            changeToTargetUsd = BigDecimal("5000"),
            changeToTargetPercentage = 5.26,
            usdPriceAvailable = true,
        )
        val expectedResponse = CryptoPriceTargetResponse(
            id = targetId,
            crypto = CryptoPriceTargetCryptoResponse(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
                price = CryptoPriceTargetCurrentPriceResponse(BigDecimal("95000")),
            ),
            targetPrice = CryptoPriceTargetValueResponse(BigDecimal("100000")),
            changeToTarget = CryptoPriceTargetChangeResponse(BigDecimal("5000"), 5.26),
        )

        every { cryptoPriceTargetServiceMock.getPriceTargetById(targetId) } returns target

        val result = cryptoPriceTargetController.getPriceTargetById(targetId)

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.ok(expectedResponse))
        verify(exactly = 1) { cryptoPriceTargetServiceMock.getPriceTargetById(targetId) }
    }

    @Test
    fun `should update a price target and return status 200`() {
        val request = UpdateCryptoPriceTargetRequest(targetPrice = "120000.00")
        val command = UpdateCryptoPriceTargetCommand(targetPrice = BigDecimal("120000.00"))
        val target = CryptoPriceTarget(
            id = targetId,
            crypto = CryptoPriceTargetCrypto(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetPrice = BigDecimal("120000.00"),
            currentPriceUsd = BigDecimal("95000"),
            changeToTargetUsd = BigDecimal("25000"),
            changeToTargetPercentage = 26.32,
            usdPriceAvailable = true,
        )
        val response = CryptoPriceTargetResponse(
            id = targetId,
            crypto = CryptoPriceTargetCryptoResponse(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
                price = CryptoPriceTargetCurrentPriceResponse(BigDecimal("95000")),
            ),
            targetPrice = CryptoPriceTargetValueResponse(BigDecimal("120000.00")),
            changeToTarget = CryptoPriceTargetChangeResponse(BigDecimal("25000"), 26.32),
        )

        every { cryptoPriceTargetServiceMock.updatePriceTarget(targetId, command) } returns target

        val result = cryptoPriceTargetController.updatePriceTarget(targetId, request)

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.ok(response))
        verify(exactly = 1) { cryptoPriceTargetServiceMock.updatePriceTarget(targetId, command) }
    }

    @Test
    fun `should delete a price target and return status 204`() {
        justRun { cryptoPriceTargetServiceMock.deletePriceTarget(targetId) }

        val result = cryptoPriceTargetController.deletePriceTarget(targetId)

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.noContent().build<Unit>())
        verify(exactly = 1) { cryptoPriceTargetServiceMock.deletePriceTarget(targetId) }
    }
}
