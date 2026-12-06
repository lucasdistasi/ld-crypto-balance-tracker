package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoPriceTargetEntity
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoPriceTargetCommand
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

    @Test
    fun `should retrieve a target by ID and calculate current price changes`() {
        val targetId = UUID.randomUUID()
        val target = priceTarget(targetId)

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.of(target)
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = "95000")

        val result = cryptoPriceTargetService.getPriceTargetById(targetId)

        assertThat(result.id).isEqualTo(targetId)
        assertThat(result.targetPrice).isEqualByComparingTo("100000")
        assertThat(result.currentPriceUsd).isEqualByComparingTo("95000")
        assertThat(result.changeToTargetUsd).isEqualByComparingTo("5000")
        assertThat(result.changeToTargetPercentage).isEqualTo(5.26)
        assertThat(result.usdPriceAvailable).isTrue()

        verifyOrder {
            cryptoPriceTargetRepository.findById(targetId)
            cryptoService.retrieveCryptoByIds("bitcoin", 1L)
        }
        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
        verify(exactly = 0) { cryptoService.saveCrypto(any(), any()) }
    }

    @Test
    fun `should return not found for an unknown target without downstream calls`() {
        val targetId = UUID.randomUUID()

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.empty()

        val exception = assertThrows<ResponseStatusException> {
            cryptoPriceTargetService.getPriceTargetById(targetId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoService.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
    }

    @Test
    fun `should update target price and recalculate changes`() {
        val targetId = UUID.randomUUID()
        val target = priceTarget(targetId)
        val savedTarget = slot<CryptoPriceTargetEntity>()
        val command = UpdateCryptoPriceTargetCommand(BigDecimal("120000"))

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.of(target)
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot("bitcoin", command.targetPrice, targetId)
        } returns false
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = "95000")
        every { cryptoPriceTargetRepository.save(capture(savedTarget)) } answers { firstArg() }

        val result = cryptoPriceTargetService.updatePriceTarget(targetId, command)

        assertThat(savedTarget.captured.targetPrice).isEqualByComparingTo("120000")
        assertThat(result.id).isEqualTo(targetId)
        assertThat(result.targetPrice).isEqualByComparingTo("120000")
        assertThat(result.currentPriceUsd).isEqualByComparingTo("95000")
        assertThat(result.changeToTargetUsd).isEqualByComparingTo("25000")
        assertThat(result.changeToTargetPercentage).isEqualTo(26.32)
        assertThat(result.usdPriceAvailable).isTrue()

        verifyOrder {
            cryptoPriceTargetRepository.findById(targetId)
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot(
                "bitcoin",
                command.targetPrice,
                targetId,
            )
            cryptoService.retrieveCryptoByIds("bitcoin", 1L)
            cryptoPriceTargetRepository.save(any())
        }
    }

    @Test
    fun `should allow updating a target to its existing price`() {
        val targetId = UUID.randomUUID()
        val target = priceTarget(targetId)
        val command = UpdateCryptoPriceTargetCommand(BigDecimal("100000"))

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.of(target)
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot("bitcoin", command.targetPrice, targetId)
        } returns false
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = "95000")
        every { cryptoPriceTargetRepository.save(any()) } answers { firstArg() }

        val result = cryptoPriceTargetService.updatePriceTarget(targetId, command)

        assertThat(result.targetPrice).isEqualByComparingTo("100000")
        verify(exactly = 1) {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot(
                "bitcoin",
                command.targetPrice,
                targetId,
            )
        }
        verify(exactly = 1) { cryptoPriceTargetRepository.save(target) }
    }

    @Test
    fun `should reject an update when another target for the crypto has the requested price`() {
        val targetId = UUID.randomUUID()
        val target = priceTarget(targetId)
        val command = UpdateCryptoPriceTargetCommand(BigDecimal("150000"))

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.of(target)
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot("bitcoin", command.targetPrice, targetId)
        } returns true

        val exception = assertThrows<ResponseStatusException> {
            cryptoPriceTargetService.updatePriceTarget(targetId, command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason)
            .isEqualTo("A price target already exists for crypto 'bitcoin' at the requested price")
        verify(exactly = 0) { cryptoService.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
    }

    @Test
    fun `should return not found when updating an unknown target`() {
        val targetId = UUID.randomUUID()

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.empty()

        val exception = assertThrows<ResponseStatusException> {
            cryptoPriceTargetService.updatePriceTarget(
                targetId,
                UpdateCryptoPriceTargetCommand(BigDecimal("120000")),
            )
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot(any(), any(), any()) }
        verify(exactly = 0) { cryptoService.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
    }

    @Test
    fun `should not update target when crypto lookup fails`() {
        val targetId = UUID.randomUUID()
        val target = priceTarget(targetId)
        val command = UpdateCryptoPriceTargetCommand(BigDecimal("120000"))

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.of(target)
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot("bitcoin", command.targetPrice, targetId)
        } returns false
        every {
            cryptoService.retrieveCryptoByIds("bitcoin", 1L)
        } throws ResponseStatusException(HttpStatus.BAD_GATEWAY, "Crypto service unavailable")

        assertThrows<ResponseStatusException> {
            cryptoPriceTargetService.updatePriceTarget(targetId, command)
        }

        assertThat(target.targetPrice).isEqualByComparingTo("100000")
        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["invalid", "0", "-1"])
    fun `should update target and return unavailable valuation for an invalid current price`(price: String) {
        val targetId = UUID.randomUUID()
        val target = priceTarget(targetId)
        val command = UpdateCryptoPriceTargetCommand(BigDecimal("120000"))

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.of(target)
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot("bitcoin", command.targetPrice, targetId)
        } returns false
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = price)
        every { cryptoPriceTargetRepository.save(any()) } answers { firstArg() }

        val result = cryptoPriceTargetService.updatePriceTarget(targetId, command)

        assertThat(result.targetPrice).isEqualByComparingTo("120000")
        assertThat(result.currentPriceUsd).isNull()
        assertThat(result.changeToTargetUsd).isNull()
        assertThat(result.changeToTargetPercentage).isNull()
        assertThat(result.usdPriceAvailable).isFalse()
    }

    @Test
    fun `should delete a target by ID without looking up crypto data`() {
        val targetId = UUID.randomUUID()

        every { cryptoPriceTargetRepository.deleteById(targetId) } returns Unit

        cryptoPriceTargetService.deletePriceTarget(targetId)

        verify(exactly = 1) { cryptoPriceTargetRepository.deleteById(targetId) }
        verify(exactly = 0) { cryptoService.retrieveCryptoByIds(any(), any()) }
    }

    private fun priceTarget(id: UUID) = CryptoPriceTargetEntity(
        id = id,
        coinGeckoId = "bitcoin",
        coinMarketCapId = 1L,
        targetPrice = BigDecimal("100000"),
    )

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
