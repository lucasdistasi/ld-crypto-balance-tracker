package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.CryptoGoal
import com.distasilucas.cryptobalancetracker.model.CryptoGoalCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalValueResponse
import com.distasilucas.cryptobalancetracker.model.response.PageCryptoGoalResponse
import com.distasilucas.cryptobalancetracker.service.CryptoGoalService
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

class CryptoGoalControllerTest {

    private val cryptoGoalServiceMock = mockk<CryptoGoalService>()
    private val cryptoGoalController = CryptoGoalController(cryptoGoalServiceMock)

    private val goalId = UUID.fromString("8c2c82e3-1d07-4d6c-bd78-071e265c5c3c")

    @Test
    fun `should return paginated goals with status 200`() {
        val pageable = PageRequest.of(2, 5, Sort.by(Sort.Direction.ASC, "coinGeckoId"))
        val page = PageCryptoGoalResponse(
            page = 2,
            totalPages = 4,
            totalElements = 19,
            currentPageSize = 5,
            hasNextPage = true,
            hasPreviousPage = true,
            content = listOf(goalResponse()),
        )

        every { cryptoGoalServiceMock.getGoals(pageable) } returns page

        val response = cryptoGoalController.getGoals(page = 2, size = 5)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.ok(page))
        verify(exactly = 1) { cryptoGoalServiceMock.getGoals(pageable) }
    }

    @Test
    fun `should retrieve a goal by ID and return status 200`() {
        every { cryptoGoalServiceMock.getGoalById(goalId) } returns goal()

        val response = cryptoGoalController.getGoalById(goalId)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.ok(goalResponse()))
        verify(exactly = 1) { cryptoGoalServiceMock.getGoalById(goalId) }
    }

    @Test
    fun `should save a goal and return status 201`() {
        val request = CreateCryptoGoalRequest(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            targetQuantity = "1.5",
        )
        val command = CreateCryptoGoalCommand(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            targetQuantity = BigDecimal("1.5"),
        )

        every { cryptoGoalServiceMock.saveGoal(command) } returns goal()

        val response = cryptoGoalController.saveGoal(request)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.status(HttpStatus.CREATED).body(goalResponse()))
        verify(exactly = 1) { cryptoGoalServiceMock.saveGoal(command) }
    }

    @Test
    fun `should update a goal and return status 200`() {
        val request = UpdateCryptoGoalRequest(targetQuantity = "1.5")
        val command = UpdateCryptoGoalCommand(targetQuantity = BigDecimal("1.5"))

        every { cryptoGoalServiceMock.updateGoal(goalId, command) } returns goal()

        val response = cryptoGoalController.updateGoal(goalId, request)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.ok(goalResponse()))
        verify(exactly = 1) { cryptoGoalServiceMock.updateGoal(goalId, command) }
    }

    @Test
    fun `should delete a goal and return status 204`() {
        justRun { cryptoGoalServiceMock.deleteGoal(goalId) }

        val response = cryptoGoalController.deleteGoal(goalId)

        assertThat(response)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.noContent().build<Unit>())
        verify(exactly = 1) { cryptoGoalServiceMock.deleteGoal(goalId) }
    }

    private fun goal() = CryptoGoal(
        id = goalId,
        crypto = CryptoGoalCrypto(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            name = "Bitcoin",
            symbol = "BTC",
            image = "https://example.com/bitcoin.png",
        ),
        targetQuantity = BigDecimal("1.5"),
        currentQuantity = BigDecimal("0.5"),
        completionPercentage = 33.33,
        remainingQuantity = BigDecimal.ONE,
        remainingValueUsd = BigDecimal("50000.00"),
        usdPriceAvailable = true,
    )

    private fun goalResponse() = CryptoGoalResponse(
        id = goalId,
        crypto = CryptoGoalCryptoResponse(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            name = "Bitcoin",
            symbol = "BTC",
            image = "https://example.com/bitcoin.png",
        ),
        targetQuantity = BigDecimal("1.5"),
        currentQuantity = BigDecimal("0.5"),
        completionPercentage = 33.33,
        remainingQuantity = BigDecimal.ONE,
        remainingValue = CryptoGoalValueResponse(BigDecimal("50000.00")),
    )
}
