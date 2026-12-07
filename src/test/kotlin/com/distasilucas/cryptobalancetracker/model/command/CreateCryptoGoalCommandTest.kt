package com.distasilucas.cryptobalancetracker.model.command

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.math.BigDecimal

class CreateCryptoGoalCommandTest {

    @Test
    fun `should create a valid command from request values`() {
        val command = CreateCryptoGoalCommand.create(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            targetQuantity = "0.3300",
        )

        assertThat(command)
            .isEqualTo(
                CreateCryptoGoalCommand("bitcoin", 1L, BigDecimal("0.3300"))
            )
    }

    @Test
    fun `should reject a malformed target quantity`() {
        val exception = assertThrows<IllegalArgumentException> {
            CreateCryptoGoalCommand.create("bitcoin", 1L, "1.2.3")
        }

        assertThat(exception.message).isEqualTo("Target quantity must be a valid decimal string")
    }

    @Test
    fun `should reject a missing target quantity`() {
        val exception = assertThrows<IllegalArgumentException> {
            CreateCryptoGoalCommand.create("bitcoin", 1L, null)
        }

        assertThat(exception.message).isEqualTo("Target quantity cannot be null")
    }

    @Test
    fun `should accept target quantity at the integer and fraction digit limits`() {
        val targetQuantity = "99999999999999999999.123456789012345678"

        val command = CreateCryptoGoalCommand.create("bitcoin", 1L, targetQuantity)

        assertThat(command.targetQuantity).isEqualByComparingTo(targetQuantity)
    }

    @ParameterizedTest
    @ValueSource(strings = ["100000000000000000000", "0.0000000000000000001"])
    fun `should reject target quantity beyond either digit limit`(targetQuantity: String) {
        val exception = assertThrows<IllegalArgumentException> {
            CreateCryptoGoalCommand.create("bitcoin", 1L, targetQuantity)
        }

        assertThat(exception.message)
            .isEqualTo("Target quantity must have at most 20 integer digits and 18 fraction digits")
    }

    @ParameterizedTest
    @ValueSource(strings = ["100000000000000000000", "0.0000000000000000001"])
    fun `should reject directly constructed command beyond either digit limit`(targetQuantity: String) {
        val exception = assertThrows<IllegalArgumentException> {
            CreateCryptoGoalCommand("bitcoin", 1L, BigDecimal(targetQuantity))
        }

        assertThat(exception.message)
            .isEqualTo("Target quantity must have at most 20 integer digits and 18 fraction digits")
    }
}
