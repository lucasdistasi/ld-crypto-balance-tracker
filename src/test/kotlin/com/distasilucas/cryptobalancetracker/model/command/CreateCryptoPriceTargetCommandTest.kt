package com.distasilucas.cryptobalancetracker.model.command

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal

class CreateCryptoPriceTargetCommandTest {

    @Test
    fun `should create a valid command from nullable request values`() {
        val command = CreateCryptoPriceTargetCommand.create(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            targetPrice = "100000.00",
        )

        assertThat(command).isEqualTo(
            CreateCryptoPriceTargetCommand(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                targetPrice = BigDecimal("100000.00"),
            )
        )
    }

    @Test
    fun `should reject null request values while creating a command`() {
        val exception = assertThrows<IllegalArgumentException> {
            CreateCryptoPriceTargetCommand.create(
                coinGeckoId = null,
                coinMarketCapId = null,
                targetPrice = null,
            )
        }

        assertThat(exception.message).isEqualTo("CoinGecko ID cannot be null or blank")
    }

    @Test
    fun `should reject invalid values in a directly constructed command`() {
        val exception = assertThrows<IllegalArgumentException> {
            CreateCryptoPriceTargetCommand(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                targetPrice = BigDecimal.ZERO,
            )
        }

        assertThat(exception.message).isEqualTo("Target price must be greater than zero")
    }

    @Test
    fun `should reject a target price that exceeds the supported scale`() {
        val exception = assertThrows<IllegalArgumentException> {
            CreateCryptoPriceTargetCommand.create(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                targetPrice = "0.0000000000000000001",
            )
        }

        assertThat(exception.message)
            .isEqualTo("Target price must have at most 20 integer digits and 18 fraction digits")
    }
}
