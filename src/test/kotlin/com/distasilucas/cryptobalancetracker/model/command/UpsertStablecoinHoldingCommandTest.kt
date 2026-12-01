package com.distasilucas.cryptobalancetracker.model.command

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.util.UUID

class UpsertStablecoinHoldingCommandTest {

    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")

    @Test
    fun `should create a valid command from nullable request values`() {
        val command = UpsertStablecoinHoldingCommand.create(
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            quantity = BigDecimal("100.0"),
            platformId = platformId,
        )

        assertThat(command).isEqualTo(
            UpsertStablecoinHoldingCommand(
                coinGeckoId = "tether",
                coinMarketCapId = 825L,
                quantity = BigDecimal("100.0"),
                platformId = platformId,
            )
        )
    }

    @Test
    fun `should reject null request values while creating a command`() {
        val exception = assertThrows<IllegalArgumentException> {
            UpsertStablecoinHoldingCommand.create(
                coinGeckoId = null,
                coinMarketCapId = null,
                quantity = null,
                platformId = null,
            )
        }

        assertThat(exception.message).isEqualTo("CoinGecko ID cannot be null or blank")
    }

    @Test
    fun `should reject invalid values in a directly constructed command`() {
        val exception = assertThrows<IllegalArgumentException> {
            UpsertStablecoinHoldingCommand(
                coinGeckoId = "tether",
                coinMarketCapId = 825L,
                quantity = BigDecimal.ZERO,
                platformId = platformId,
            )
        }

        assertThat(exception.message).isEqualTo("Quantity must be greater than zero")
    }
}
