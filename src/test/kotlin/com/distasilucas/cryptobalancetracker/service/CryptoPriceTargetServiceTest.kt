package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoPriceTargetEntity
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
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
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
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
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(btc = BigDecimal("1"))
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
        assertThat(result.currentPriceBtc).isEqualByComparingTo("1")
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
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("10"))
        every { cryptoService.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoPriceTargetRepository.save(capture(savedTarget)) } answers { firstArg() }

        val result = cryptoPriceTargetService.savePriceTarget(lowerTargetCommand)

        assertThat(result.currentPriceUsd).isEqualByComparingTo("10")
        assertThat(result.changeToTargetUsd).isEqualByComparingTo("-5")
        assertThat(result.changeToTargetPercentage).isEqualTo(-50.0)
        assertThat(result.usdPriceAvailable).isTrue()
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1"])
    fun `should persist target and return unavailable valuation for a non-positive current price`(price: String) {
        val savedTarget = slot<CryptoPriceTargetEntity>()

        every { cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin") } returns 0L
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice("bitcoin", BigDecimal("100000.00"))
        } returns false
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal(price))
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
    fun `should not persist target when saving crypto fails`() {
        every { cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin") } returns 0L
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice("bitcoin", BigDecimal("100000.00"))
        } returns false
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse()
        every {
            cryptoService.saveCrypto("bitcoin", 1L)
        } throws ResponseStatusException(HttpStatus.BAD_GATEWAY, "Crypto service unavailable")

        assertThrows<ResponseStatusException> {
            cryptoPriceTargetService.savePriceTarget(command)
        }

        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
    }

    @Test
    fun `should retrieve a target by ID and calculate current price changes`() {
        val targetId = UUID.randomUUID()
        val target = priceTarget(targetId)

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.of(target)
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("95000"))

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

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1"])
    fun `should return unavailable valuation for a non-positive price by ID`(price: String) {
        val targetId = UUID.randomUUID()

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.of(priceTarget(targetId))
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal(price))

        val result = cryptoPriceTargetService.getPriceTargetById(targetId)

        assertThat(result.currentPriceUsd).isNull()
        assertThat(result.changeToTargetUsd).isNull()
        assertThat(result.changeToTargetPercentage).isNull()
        assertThat(result.usdPriceAvailable).isFalse()
    }

    @Test
    fun `should return a paginated list with target prices ordered as provided`() {
        val firstTargetId = UUID.randomUUID()
        val secondTargetId = UUID.randomUUID()
        val firstTarget = priceTarget(firstTargetId)
        val secondTarget = priceTarget(secondTargetId, targetPrice = BigDecimal("120000"))
        val pageable = PageRequest.of(
            0,
            2,
            Sort.by(Sort.Direction.ASC, "coinGeckoId", "targetPrice"),
        )

        every {
            cryptoPriceTargetRepository.findAll(pageable)
        } returns PageImpl(listOf(firstTarget, secondTarget), pageable, 3)
        every { cryptoService.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse(price = BigDecimal("95000")))

        val response = cryptoPriceTargetService.getPriceTargets(pageable)

        assertThat(response.page).isZero()
        assertThat(response.totalPages).isEqualTo(2)
        assertThat(response.totalElements).isEqualTo(3)
        assertThat(response.currentPageSize).isEqualTo(2)
        assertThat(response.hasNextPage).isTrue()
        assertThat(response.hasPreviousPage).isFalse()
        assertThat(response.content).hasSize(2)
        assertThat(response.content.map { it.id }).containsExactly(firstTargetId, secondTargetId)
        assertThat(response.content.map { it.targetPrice.usd }).containsExactly(BigDecimal("100000"), BigDecimal("120000"))
        assertThat(response.content.map { it.changeToTarget.usd }).containsExactly(BigDecimal("5000"), BigDecimal("25000"))

        verifyOrder {
            cryptoPriceTargetRepository.findAll(pageable)
            cryptoService.retrieveAllByIds(setOf("bitcoin"))
        }
        verify(exactly = 0) { cryptoService.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoPriceTargetRepository.save(any()) }
    }

    @Test
    fun `should retain a paginated target and mark its non-positive price valuation unavailable`() {
        val targetId = UUID.randomUUID()
        val pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "coinGeckoId", "targetPrice"))

        every {
            cryptoPriceTargetRepository.findAll(pageable)
        } returns PageImpl(listOf(priceTarget(targetId)), pageable, 1)
        every { cryptoService.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse(price = BigDecimal("0")))

        val response = cryptoPriceTargetService.getPriceTargets(pageable)

        assertThat(response.content).hasSize(1)
        assertThat(response.content.single().id).isEqualTo(targetId)
        assertThat(response.content.single().crypto.price.usd).isNull()
        assertThat(response.content.single().crypto.valuationStatus).isEqualTo(CryptoValuationStatus.UNAVAILABLE)
        assertThat(response.content.single().changeToTarget.usd).isNull()
        assertThat(response.content.single().changeToTarget.percentage).isNull()
    }

    @Test
    fun `should return an empty page without calling the crypto service`() {
        val pageable = PageRequest.of(
            2,
            5,
            Sort.by(Sort.Direction.ASC, "coinGeckoId", "targetPrice"),
        )

        every { cryptoPriceTargetRepository.findAll(pageable) } returns PageImpl(emptyList(), pageable, 0)

        val response = cryptoPriceTargetService.getPriceTargets(pageable)

        assertThat(response.page).isEqualTo(2)
        assertThat(response.totalPages).isZero()
        assertThat(response.totalElements).isZero()
        assertThat(response.currentPageSize).isZero()
        assertThat(response.hasNextPage).isFalse()
        assertThat(response.hasPreviousPage).isTrue()
        assertThat(response.content).isEmpty()
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should fail the page when a target crypto is missing from the batch response`() {
        val targetId = UUID.randomUUID()
        val pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "coinGeckoId", "targetPrice"))

        every {
            cryptoPriceTargetRepository.findAll(pageable)
        } returns PageImpl(listOf(priceTarget(targetId)), pageable, 1)
        every { cryptoService.retrieveAllByIds(setOf("bitcoin")) } returns emptyList()

        val exception = assertThrows<ResponseStatusException> {
            cryptoPriceTargetService.getPriceTargets(pageable)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_GATEWAY)
        verify(exactly = 0) { cryptoService.retrieveCryptoByIds(any(), any()) }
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
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("95000"))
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
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("95000"))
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
    @ValueSource(strings = ["0", "-1"])
    fun `should update target and return unavailable valuation for a non-positive current price`(price: String) {
        val targetId = UUID.randomUUID()
        val target = priceTarget(targetId)
        val command = UpdateCryptoPriceTargetCommand(BigDecimal("120000"))

        every { cryptoPriceTargetRepository.findById(targetId) } returns Optional.of(target)
        every {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot("bitcoin", command.targetPrice, targetId)
        } returns false
        every { cryptoService.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal(price))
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

    private fun priceTarget(
        id: UUID,
        coinGeckoId: String = "bitcoin",
        coinMarketCapId: Long = 1L,
        targetPrice: BigDecimal = BigDecimal("100000"),
    ) = CryptoPriceTargetEntity(
        id = id,
        coinGeckoId = coinGeckoId,
        coinMarketCapId = coinMarketCapId,
        targetPrice = targetPrice,
    )

    private fun cryptoResponse(price: BigDecimal = BigDecimal("95000"), btc: BigDecimal? = null) = CryptoResponse(
        name = "Bitcoin",
        coingeckoId = "bitcoin",
        symbol = "BTC",
        image = "https://example.com/bitcoin.png",
        price = Price(usd = price, btc = btc),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = false,
    )
}
