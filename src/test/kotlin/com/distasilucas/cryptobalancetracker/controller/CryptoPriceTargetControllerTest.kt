package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.CryptoPriceTarget
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTargetCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetCurrentPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetValueResponse
import com.distasilucas.cryptobalancetracker.service.CryptoPriceTargetService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import java.math.BigDecimal
import java.util.UUID

class CryptoPriceTargetControllerTest {

    private val cryptoPriceTargetService = mockk<CryptoPriceTargetService>()
    private val controller = CryptoPriceTargetController(cryptoPriceTargetService)

    private val targetId = UUID.fromString("8c2c82e3-1d07-4d6c-bd78-071e265c5c3c")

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
                price = CryptoPriceTargetCurrentPriceResponse("5"),
            ),
            targetPrice = CryptoPriceTargetValueResponse("100000"),
            changeToTarget = CryptoPriceTargetChangeResponse("99995", 1999900.0),
        )

        every { cryptoPriceTargetService.savePriceTarget(command) } returns target

        val result = controller.savePriceTarget(request)

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.status(HttpStatus.CREATED).body(response))
        verify(exactly = 1) { cryptoPriceTargetService.savePriceTarget(command) }
    }
}
