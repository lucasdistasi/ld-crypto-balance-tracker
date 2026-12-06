package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoPriceTargetEntity
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.repository.CryptoPriceTargetRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.*

class CryptoPriceTargetServiceTest {

    private val cryptoPriceTargetRepository = mockk<CryptoPriceTargetRepository>()
    private val cryptoService = mockk<CryptoService>()
    private val cryptoPriceTargetService = CryptoPriceTargetService(cryptoPriceTargetRepository, cryptoService)

    private val command = CreateCryptoPriceTargetCommand("bitcoin", 1L, BigDecimal("100000.00"))

    @Test
    fun `should create a price target and register the crypto for price tracking`() {
        val targetId = UUID.fromString("8c2c82e3-1d07-4d6c-bd78-071e265c5c3c")
        val savedTarget = slot<CryptoPriceTargetEntity>()

        every { cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin") } returns 4L
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice("bitcoin", BigDecimal("100000.00"))
        } returns false
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse()
        every { cryptoService.saveCrypto("bitcoin", 1L) } returns Unit
        every {
            cryptoPriceTargetRepository.save(capture(savedTarget))
        } answers { firstArg<CryptoPriceTargetEntity>().apply { id = targetId } }

        val result = cryptoPriceTargetService.savePriceTarget(command)

        assertThat(result.id).isEqualTo(targetId)
        assertThat(result.crypto.coinGeckoId).isEqualTo("bitcoin")
        assertThat(result.crypto.coinMarketCapId).isEqualTo(1L)
        assertThat(result.crypto.name).isEqualTo("Bitcoin")
        assertThat(result.crypto.symbol).isEqualTo("BTC")
        assertThat(result.crypto.image).isEqualTo("https://example.com/bitcoin.png")
        assertThat(result.targetPrice).isEqualByComparingTo("100000.00")
        assertThat(result.currentPriceUsd).isEqualByComparingTo("95000")
        assertThat(result.changeToTargetUsd).isEqualByComparingTo("5000")
        assertThat(result.changeToTargetPercentage).isEqualTo(5.26)
        assertThat(result.usdPriceAvailable).isTrue()
        assertThat(savedTarget.captured.targetPrice).isEqualByComparingTo("100000.00")

        verifyOrder {
            cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin")
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice("bitcoin", BigDecimal("100000.00"))
            cryptoService.retrieveCryptoByIds("bitcoin", 1L)
            cryptoService.saveCrypto("bitcoin", 1L)
            cryptoPriceTargetRepository.save(any())
        }
    }

    @Test
    fun `should calculate signed changes when current price is above the target`() {
        val savedTarget = slot<CryptoPriceTargetEntity>()
        val lowerTargetCommand = CreateCryptoPriceTargetCommand("bitcoin", 1L, BigDecimal("5"))

        every { cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin") } returns 0L
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice("bitcoin", BigDecimal("5"))
        } returns false
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = "10")
        every { cryptoService.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoPriceTargetRepository.save(capture(savedTarget)) } answers { firstArg() }

        val result = cryptoPriceTargetService.savePriceTarget(lowerTargetCommand)

        assertThat(result.currentPriceUsd).isEqualByComparingTo("10")
        assertThat(result.changeToTargetUsd).isEqualByComparingTo("-5")
        assertThat(result.changeToTargetPercentage).isEqualTo(-50.0)
        assertThat(result.usdPriceAvailable).isTrue()
    }

    @ParameterizedTest
    @ValueSource(strings = ["invalid", "0", "-1"])
    fun `should persist target and return unavailable valuation for an invalid current price`(price: String) {
        val savedTarget = slot<CryptoPriceTargetEntity>()

        every { cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin") } returns 0L
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice("bitcoin", BigDecimal("100000.00"))
        } returns false
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = price)
        every { cryptoService.saveCrypto("bitcoin", 1L) } returns Unit
        every {
            cryptoPriceTargetRepository.save(capture(savedTarget))
        } answers {
            firstArg<CryptoPriceTargetEntity>().apply { id = UUID.fromString("8c2c82e3-1d07-4d6c-bd78-071e265c5c3c") }
        }

        val result = cryptoPriceTargetService.savePriceTarget(command)

        assertThat(savedTarget.captured.targetPrice).isEqualByComparingTo("100000.00")
        assertThat(result.currentPriceUsd).isNull()
        assertThat(result.changeToTargetUsd).isNull()
        assertThat(result.changeToTargetPercentage).isNull()
        assertThat(result.usdPriceAvailable).isFalse()
    }

    @Test
    fun `should reject creation when crypto already has five price targets`() {
        every { cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin") } returns 5L

        val exception = assertThrows<ResponseStatusException> {
            cryptoPriceTargetService.savePriceTarget(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        verify(exactly = 0) { cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice(any(), any()) }
        verify(exactly = 0) { cryptoService.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoService.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
    }

    @Test
    fun `should reject creation when database already contains more than five targets`() {
        every { cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin") } returns 6L

        val exception = assertThrows<ResponseStatusException> {
            cryptoPriceTargetService.savePriceTarget(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).isEqualTo("Crypto with CoinGecko ID 'bitcoin' already has the maximum of 5 price targets")
        verify(exactly = 0) { cryptoService.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
    }

    @Test
    fun `should reject an identical target price for the same crypto`() {
        every { cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin") } returns 2L
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice("bitcoin", BigDecimal("100000.00"))
        } returns true

        val exception = assertThrows<ResponseStatusException> {
            cryptoPriceTargetService.savePriceTarget(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).isEqualTo("A price target already exists for crypto 'bitcoin' at the requested price")
        verify(exactly = 0) { cryptoService.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoService.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
    }

    @Test
    fun `should not persist target when the crypto lookup fails`() {
        every { cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin") } returns 0L
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice("bitcoin", BigDecimal("100000.00"))
        } returns false
        every {
            cryptoService.retrieveCryptoByIds("bitcoin", 1L)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Crypto not found")

        assertThrows<ResponseStatusException> {
            cryptoPriceTargetService.savePriceTarget(command)
        }

        verify(exactly = 0) { cryptoService.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
    }

    private fun cryptoResponse(price: String = "95000") = CryptoResponse(
        name = "Bitcoin",
        coingeckoId = "bitcoin",
        symbol = "BTC",
        image = "https://example.com/bitcoin.png",
        price = price,
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        isStablecoin = false,
    )
}
