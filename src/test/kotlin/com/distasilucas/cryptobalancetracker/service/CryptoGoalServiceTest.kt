package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoGoalEntity
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.repository.CoinGeckoIdQuantity
import com.distasilucas.cryptobalancetracker.repository.CryptoGoalRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import io.mockk.every
import io.mockk.justRun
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
import java.util.Optional
import java.util.UUID

class CryptoGoalServiceTest {

    private val cryptoGoalRepositoryMock = mockk<CryptoGoalRepository>()
    private val cryptoHoldingRepositoryMock = mockk<CryptoHoldingRepository>()
    private val cryptoServiceMock = mockk<CryptoService>()
    private val cryptoGoalService = CryptoGoalService(
        cryptoGoalRepositoryMock,
        cryptoHoldingRepositoryMock,
        cryptoServiceMock,
    )

    private val command = CreateCryptoGoalCommand("bitcoin", 1L, BigDecimal("0.33"))

    @Test
    fun `should create goal and calculate current progress and remaining USD value`() {
        val savedGoal = slot<CryptoGoalEntity>()

        every { cryptoGoalRepositoryMock.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 1L) } returns false
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("60000"))
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin") } returns BigDecimal("0.11")
        every { cryptoGoalRepositoryMock.save(capture(savedGoal)) } answers { firstArg() }

        val response = cryptoGoalService.saveGoal(command)

        assertThat(response.id).isEqualTo(savedGoal.captured.id)
        assertThat(response.crypto.coinGeckoId).isEqualTo("bitcoin")
        assertThat(response.crypto.coinMarketCapId).isEqualTo(1L)
        assertThat(response.crypto.name).isEqualTo("Bitcoin")
        assertThat(response.crypto.symbol).isEqualTo("BTC")
        assertThat(response.targetQuantity).isEqualByComparingTo("0.33")
        assertThat(response.currentQuantity).isEqualByComparingTo("0.11")
        assertThat(response.completionPercentage).isEqualTo(33.33)
        assertThat(response.remainingQuantity).isEqualByComparingTo("0.22")
        assertThat(response.remainingValueUsd).isEqualByComparingTo("13200.00")
        assertThat(response.usdPriceAvailable).isTrue()
        assertThat(savedGoal.captured.targetQuantity).isEqualByComparingTo("0.33")

        verifyOrder {
            cryptoGoalRepositoryMock.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 1L)
            cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L)
            cryptoServiceMock.saveCrypto("bitcoin", 1L)
            cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin")
            cryptoGoalRepositoryMock.save(any())
        }
    }

    @Test
    fun `should return capped completion and zero remaining values when holdings exceed target`() {
        every { cryptoGoalRepositoryMock.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 1L) } returns false
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("50000"))
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin") } returns BigDecimal("1.2")
        every { cryptoGoalRepositoryMock.save(any()) } answers { firstArg() }

        val response = cryptoGoalService.saveGoal(CreateCryptoGoalCommand("bitcoin", 1L, BigDecimal.ONE))

        assertThat(response.currentQuantity).isEqualByComparingTo("1.2")
        assertThat(response.completionPercentage).isEqualTo(100.0)
        assertThat(response.remainingQuantity).isEqualByComparingTo(BigDecimal.ZERO)
        assertThat(response.remainingValueUsd).isEqualByComparingTo(BigDecimal.ZERO)
    }

    @Test
    fun `should not round incomplete progress up to one hundred percent`() {
        every { cryptoGoalRepositoryMock.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 1L) } returns false
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("50000"))
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin") } returns BigDecimal("0.999999999999999999")
        every { cryptoGoalRepositoryMock.save(any()) } answers { firstArg() }

        val response = cryptoGoalService.saveGoal(CreateCryptoGoalCommand("bitcoin", 1L, BigDecimal.ONE))

        assertThat(response.completionPercentage).isEqualTo(99.99)
        assertThat(response.remainingQuantity).isEqualByComparingTo("0.000000000000000001")
    }

    @Test
    fun `should save goal with unavailable remaining value when price is not positive`() {
        every { cryptoGoalRepositoryMock.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 1L) } returns false
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("0"))
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin") } returns BigDecimal("0.5")
        every { cryptoGoalRepositoryMock.save(any()) } answers { firstArg() }

        val response = cryptoGoalService.saveGoal(CreateCryptoGoalCommand("bitcoin", 1L, BigDecimal.ONE))

        assertThat(response.completionPercentage).isEqualTo(50.0)
        assertThat(response.remainingQuantity).isEqualByComparingTo("0.5")
        assertThat(response.remainingValueUsd).isNull()
        assertThat(response.usdPriceAvailable).isFalse()
    }

    @Test
    fun `should reject duplicate CoinGecko ID before downstream calls`() {
        every { cryptoGoalRepositoryMock.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 1L) } returns true

        val exception = assertThrows<ResponseStatusException> {
            cryptoGoalService.saveGoal(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        verify(exactly = 0) { cryptoServiceMock.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoGoalRepositoryMock.save(any()) }
    }

    @Test
    fun `should reject duplicate CoinMarketCap ID before downstream calls`() {
        every { cryptoGoalRepositoryMock.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 1L) } returns true

        val exception = assertThrows<ResponseStatusException> {
            cryptoGoalService.saveGoal(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        verify(exactly = 0) { cryptoServiceMock.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoGoalRepositoryMock.save(any()) }
    }

    @Test
    fun `should not persist goal when crypto lookup fails`() {
        every { cryptoGoalRepositoryMock.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 1L) } returns false
        every {
            cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Crypto not found")

        assertThrows<ResponseStatusException> {
            cryptoGoalService.saveGoal(command)
        }

        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoGoalRepositoryMock.save(any()) }
    }

    @Test
    fun `should not persist goal when saving crypto fails`() {
        every { cryptoGoalRepositoryMock.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 1L) } returns false
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("60000"))
        every {
            cryptoServiceMock.saveCrypto("bitcoin", 1L)
        } throws ResponseStatusException(HttpStatus.BAD_GATEWAY, "Crypto service unavailable")

        assertThrows<ResponseStatusException> {
            cryptoGoalService.saveGoal(command)
        }

        verify(exactly = 0) { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId(any()) }
        verify(exactly = 0) { cryptoGoalRepositoryMock.save(any()) }
    }

    @Test
    fun `should update target quantity and return recalculated goal progress`() {
        val goalId = UUID.randomUUID()
        val existingGoal = goalEntity(goalId)
        val savedGoal = slot<CryptoGoalEntity>()

        every { cryptoGoalRepositoryMock.findById(goalId) } returns Optional.of(existingGoal)
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("50000"))
        every { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin") } returns BigDecimal("0.5")
        every { cryptoGoalRepositoryMock.save(capture(savedGoal)) } answers { firstArg() }

        val response = cryptoGoalService.updateGoal(
            goalId,
            UpdateCryptoGoalCommand(BigDecimal("1.5")),
        )

        assertThat(savedGoal.captured.targetQuantity).isEqualByComparingTo("1.5")
        assertThat(response.id).isEqualTo(goalId)
        assertThat(response.targetQuantity).isEqualByComparingTo("1.5")
        assertThat(response.currentQuantity).isEqualByComparingTo("0.5")
        assertThat(response.completionPercentage).isEqualTo(33.33)
        assertThat(response.remainingQuantity).isEqualByComparingTo("1")
        assertThat(response.remainingValueUsd).isEqualByComparingTo("50000.00")
        assertThat(response.usdPriceAvailable).isTrue()

        verifyOrder {
            cryptoGoalRepositoryMock.findById(goalId)
            cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L)
            cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin")
            cryptoGoalRepositoryMock.save(any())
        }
    }

    @Test
    fun `should persist updated target with unavailable value when price is not positive`() {
        val goalId = UUID.randomUUID()
        val existingGoal = goalEntity(goalId)
        val savedGoal = slot<CryptoGoalEntity>()

        every { cryptoGoalRepositoryMock.findById(goalId) } returns Optional.of(existingGoal)
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns cryptoResponse(price = BigDecimal("0"))
        every { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin") } returns BigDecimal("0.5")
        every { cryptoGoalRepositoryMock.save(capture(savedGoal)) } answers { firstArg() }

        val response = cryptoGoalService.updateGoal(
            goalId,
            UpdateCryptoGoalCommand(BigDecimal.ONE),
        )

        assertThat(savedGoal.captured.targetQuantity).isEqualByComparingTo(BigDecimal.ONE)
        assertThat(response.remainingQuantity).isEqualByComparingTo("0.5")
        assertThat(response.remainingValueUsd).isNull()
        assertThat(response.usdPriceAvailable).isFalse()
    }

    @Test
    fun `should not update goal when downstream crypto lookup fails`() {
        val goalId = UUID.randomUUID()
        val existingGoal = goalEntity(goalId)

        every { cryptoGoalRepositoryMock.findById(goalId) } returns Optional.of(existingGoal)
        every {
            cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L)
        } throws ResponseStatusException(HttpStatus.BAD_GATEWAY, "Crypto service unavailable")

        assertThrows<ResponseStatusException> {
            cryptoGoalService.updateGoal(
                goalId,
                UpdateCryptoGoalCommand(BigDecimal("1.5")),
            )
        }

        assertThat(existingGoal.targetQuantity).isEqualByComparingTo("0.33")
        verify(exactly = 0) { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId(any()) }
        verify(exactly = 0) { cryptoGoalRepositoryMock.save(any()) }
    }

    @Test
    fun `should return not found when updating an unknown goal`() {
        val goalId = UUID.randomUUID()

        every { cryptoGoalRepositoryMock.findById(goalId) } returns Optional.empty()

        val exception = assertThrows<ResponseStatusException> {
            cryptoGoalService.updateGoal(goalId, UpdateCryptoGoalCommand(BigDecimal("1.5")))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoServiceMock.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoGoalRepositoryMock.save(any()) }
    }

    @Test
    fun `should delete a goal by ID without looking up crypto data`() {
        val goalId = UUID.randomUUID()

        justRun { cryptoGoalRepositoryMock.deleteById(goalId) }

        cryptoGoalService.deleteGoal(goalId)

        verify(exactly = 1) { cryptoGoalRepositoryMock.deleteById(goalId) }
        verify(exactly = 0) { cryptoServiceMock.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId(any()) }
    }

    @Test
    fun `should retrieve goal by ID with current progress`() {
        val goalId = UUID.randomUUID()

        every { cryptoGoalRepositoryMock.findById(goalId) } returns Optional.of(goalEntity(goalId))
        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse(price = BigDecimal("60000")))
        every { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin") } returns BigDecimal("0.11")

        val response = cryptoGoalService.getGoalById(goalId)

        assertThat(response.id).isEqualTo(goalId)
        assertThat(response.crypto.name).isEqualTo("Bitcoin")
        assertThat(response.crypto.symbol).isEqualTo("BTC")
        assertThat(response.targetQuantity).isEqualByComparingTo("0.33")
        assertThat(response.currentQuantity).isEqualByComparingTo("0.11")
        assertThat(response.completionPercentage).isEqualTo(33.33)
        assertThat(response.remainingQuantity).isEqualByComparingTo("0.22")
        assertThat(response.remainingValueUsd).isEqualByComparingTo("13200")

        verifyOrder {
            cryptoGoalRepositoryMock.findById(goalId)
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin"))
            cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin")
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1"])
    fun `should return unavailable remaining value for a non-positive price by ID`(price: String) {
        val goalId = UUID.randomUUID()

        every { cryptoGoalRepositoryMock.findById(goalId) } returns Optional.of(goalEntity(goalId))
        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse(BigDecimal(price)))
        every { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId("bitcoin") } returns BigDecimal("0.11")

        val response = cryptoGoalService.getGoalById(goalId)

        assertThat(response.id).isEqualTo(goalId)
        assertThat(response.remainingQuantity).isEqualByComparingTo("0.22")
        assertThat(response.remainingValueUsd).isNull()
        assertThat(response.usdPriceAvailable).isFalse()
    }

    @Test
    fun `should return not found for an unknown goal ID without downstream calls`() {
        val goalId = UUID.randomUUID()

        every { cryptoGoalRepositoryMock.findById(goalId) } returns Optional.empty()

        val exception = assertThrows<ResponseStatusException> {
            cryptoGoalService.getGoalById(goalId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId(any()) }
    }

    @Test
    fun `should return bad gateway when goal crypto metadata is unavailable`() {
        val goalId = UUID.randomUUID()

        every { cryptoGoalRepositoryMock.findById(goalId) } returns Optional.of(goalEntity(goalId))
        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns emptyList()

        val exception = assertThrows<ResponseStatusException> {
            cryptoGoalService.getGoalById(goalId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_GATEWAY)
        verify(exactly = 0) { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoId(any()) }
    }

    @Test
    fun `should return a page with complete goals and derived progress`() {
        val goalId = UUID.randomUUID()
        val pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "coinGeckoId"))
        val goal = goalEntity(goalId)

        every { cryptoGoalRepositoryMock.findAll(pageable) } returns PageImpl(listOf(goal), pageable, 11)
        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse(price = BigDecimal("50000")))
        every {
            cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoIds(setOf("bitcoin"))
        } returns listOf(CoinGeckoIdQuantity("bitcoin", BigDecimal("0.5")))

        val response = cryptoGoalService.getGoals(pageable)

        assertThat(response.page).isEqualTo(0)
        assertThat(response.totalPages).isEqualTo(2)
        assertThat(response.totalElements).isEqualTo(11)
        assertThat(response.currentPageSize).isEqualTo(1)
        assertThat(response.hasNextPage).isTrue()
        assertThat(response.hasPreviousPage).isFalse()
        assertThat(response.content).hasSize(1)

        val goalResponse = response.content.single()

        assertThat(goalResponse.id).isEqualTo(goalId)
        assertThat(goalResponse.crypto.name).isEqualTo("Bitcoin")
        assertThat(goalResponse.crypto.symbol).isEqualTo("BTC")
        assertThat(goalResponse.targetQuantity).isEqualTo("0.33")
        assertThat(goalResponse.currentQuantity).isEqualTo("0.5")
        assertThat(goalResponse.completionPercentage).isEqualTo(100.0)
        assertThat(goalResponse.remainingQuantity).isEqualTo("0")
        assertThat(goalResponse.remainingValue.usd).isEqualTo("0")

        verifyOrder {
            cryptoGoalRepositoryMock.findAll(pageable)
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin"))
            cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoIds(setOf("bitcoin"))
        }
    }

    @Test
    fun `should retain a paginated goal and mark its non-positive price valuation unavailable`() {
        val goalId = UUID.randomUUID()
        val pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "coinGeckoId"))

        every { cryptoGoalRepositoryMock.findAll(pageable) } returns PageImpl(listOf(goalEntity(goalId)), pageable, 1)
        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse(price = BigDecimal("0")))
        every {
            cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoIds(setOf("bitcoin"))
        } returns listOf(CoinGeckoIdQuantity("bitcoin", BigDecimal("0.11")))

        val response = cryptoGoalService.getGoals(pageable)

        assertThat(response.content).hasSize(1)
        assertThat(response.content.single().id).isEqualTo(goalId)
        assertThat(response.content.single().remainingQuantity).isEqualTo("0.22")
        assertThat(response.content.single().remainingValue.usd).isNull()
        assertThat(response.content.single().crypto.valuationStatus)
            .isEqualTo(com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus.UNAVAILABLE)
    }

    @Test
    fun `should use zero current quantity when a paginated goal has no positive holdings row`() {
        val goalId = UUID.randomUUID()
        val pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "coinGeckoId"))

        every { cryptoGoalRepositoryMock.findAll(pageable) } returns PageImpl(listOf(goalEntity(goalId)), pageable, 1)
        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse(price = BigDecimal("50000")))
        every { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoIds(setOf("bitcoin")) } returns emptyList()

        val response = cryptoGoalService.getGoals(pageable)

        assertThat(response.content).hasSize(1)
        assertThat(response.content.single().currentQuantity).isEqualTo("0")
        assertThat(response.content.single().remainingQuantity).isEqualTo("0.33")
    }

    @Test
    fun `should return an empty page without calling downstream services`() {
        val pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "coinGeckoId"))

        every { cryptoGoalRepositoryMock.findAll(pageable) } returns PageImpl(emptyList(), pageable, 0)

        val response = cryptoGoalService.getGoals(pageable)

        assertThat(response.page).isEqualTo(0)
        assertThat(response.totalPages).isZero()
        assertThat(response.totalElements).isZero()
        assertThat(response.currentPageSize).isZero()
        assertThat(response.hasNextPage).isFalse()
        assertThat(response.hasPreviousPage).isFalse()
        assertThat(response.content).isEmpty()
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoIds(any()) }
    }

    @Test
    fun `should fail the page when any goal crypto metadata is missing`() {
        val goalId = UUID.randomUUID()
        val pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "coinGeckoId"))

        every { cryptoGoalRepositoryMock.findAll(pageable) } returns PageImpl(listOf(goalEntity(goalId)), pageable, 1)
        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns emptyList()

        val exception = assertThrows<ResponseStatusException> {
            cryptoGoalService.getGoals(pageable)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_GATEWAY)
        verify(exactly = 0) { cryptoHoldingRepositoryMock.sumPositiveHoldingsByCoinGeckoIds(any()) }
    }

    private fun goalEntity(id: UUID) = CryptoGoalEntity(
        id = id,
        coinGeckoId = "bitcoin",
        coinMarketCapId = 1L,
        targetQuantity = BigDecimal("0.33"),
    )

    private fun cryptoResponse(price: BigDecimal) = CryptoResponse(
        name = "Bitcoin",
        coingeckoId = "bitcoin",
        symbol = "BTC",
        image = "https://example.com/bitcoin.png",
        price = Price(usd = price, btc = null),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = false,
    )
}
