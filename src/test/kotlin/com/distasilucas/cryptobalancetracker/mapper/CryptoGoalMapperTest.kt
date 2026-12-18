package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.model.CryptoGoal
import com.distasilucas.cryptobalancetracker.model.CryptoGoalCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.util.UUID

class CryptoGoalMapperTest {

    private val goalId = UUID.fromString("6b20ca82-7501-4f69-bf99-23d2b8a94b87")

    @Test
    fun `should map create request to command`() {
        val request = CreateCryptoGoalRequest(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            targetQuantity = "0.3300",
        )

        assertThat(request.toCommand())
            .isEqualTo(
                CreateCryptoGoalCommand("bitcoin", 1L, BigDecimal("0.3300"))
            )
    }

    @Test
    fun `should map update request to command`() {
        val request = UpdateCryptoGoalRequest(targetQuantity = "1.5000")

        assertThat(request.toCommand()).isEqualTo(UpdateCryptoGoalCommand(BigDecimal("1.5000")))
    }

    @Test
    fun `should preserve quantities and remaining USD precision`() {
        val goal = goal(
            targetQuantity = BigDecimal("1.230000"),
            currentQuantity = BigDecimal("0.200000"),
            remainingQuantity = BigDecimal("1.030000"),
            remainingValueUsd = BigDecimal("1.005"),
        )

        assertThat(goal.toResponse()).isEqualTo(
            CryptoGoalResponse(
                id = goalId,
                crypto = cryptoResponse(),
                targetQuantity = BigDecimal("1.230000"),
                currentQuantity = BigDecimal("0.200000"),
                completionPercentage = 16.0,
                remainingQuantity = BigDecimal("1.030000"),
                remainingValue = CryptoGoalValueResponse(BigDecimal("1.005")),
            ),
        )
    }

    @Test
    fun `should preserve remaining USD without presentation formatting`() {
        val goal = goal(remainingValueUsd = BigDecimal("1.000000000000000000"))

        assertThat(goal.toResponse().remainingValue.usd).isEqualTo(BigDecimal("1.000000000000000000"))
    }

    @Test
    fun `should map null remaining USD and unavailable valuation marker`() {
        val goal = goal(
            remainingValueUsd = null,
            usdPriceAvailable = false,
        )

        val response = goal.toResponse()

        assertThat(response.remainingValue.usd).isNull()
        assertThat(response.crypto.valuationStatus).isEqualTo(CryptoValuationStatus.UNAVAILABLE)
    }

    @Test
    fun `should not map an unpersisted goal without an ID to a response`() {
        val exception = assertThrows<IllegalArgumentException> {
            goal(id = null).toResponse()
        }

        assertThat(exception.message).isEqualTo("Persisted crypto goal must have an ID")
    }

    private fun goal(
        id: UUID? = goalId,
        targetQuantity: BigDecimal = BigDecimal("1.23"),
        currentQuantity: BigDecimal = BigDecimal("0.2"),
        remainingQuantity: BigDecimal = BigDecimal("1.03"),
        remainingValueUsd: BigDecimal? = BigDecimal("1.00"),
        usdPriceAvailable: Boolean = true,
    ) = CryptoGoal(
        id = id,
        crypto = CryptoGoalCrypto(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            name = "Bitcoin",
            symbol = "BTC",
            image = "https://example.com/bitcoin.png",
        ),
        targetQuantity = targetQuantity,
        currentQuantity = currentQuantity,
        completionPercentage = 16.0,
        remainingQuantity = remainingQuantity,
        remainingValueUsd = remainingValueUsd,
        usdPriceAvailable = usdPriceAvailable,
    )

    private fun cryptoResponse(
        valuationStatus: CryptoValuationStatus? = null,
    ) = CryptoGoalCryptoResponse(
        coinGeckoId = "bitcoin",
        coinMarketCapId = 1L,
        name = "Bitcoin",
        symbol = "BTC",
        image = "https://example.com/bitcoin.png",
        valuationStatus = valuationStatus,
    )
}
