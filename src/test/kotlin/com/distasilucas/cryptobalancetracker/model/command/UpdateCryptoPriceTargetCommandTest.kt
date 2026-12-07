package com.distasilucas.cryptobalancetracker.model.command

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal

class UpdateCryptoPriceTargetCommandTest {

    @Test
    fun `should create a valid command from request value`() {
        val command = UpdateCryptoPriceTargetCommand.create("100000.00")

        assertThat(command).isEqualTo(UpdateCryptoPriceTargetCommand(BigDecimal("100000.00")))
    }

    @Test
    fun `should reject a null target price`() {
        val exception = assertThrows<IllegalArgumentException> {
            UpdateCryptoPriceTargetCommand.create(null)
        }

        assertThat(exception.message).isEqualTo("Target price cannot be null")
    }

    @Test
    fun `should reject an invalid directly constructed command`() {
        val exception = assertThrows<IllegalArgumentException> {
            UpdateCryptoPriceTargetCommand(BigDecimal.ZERO)
        }

        assertThat(exception.message).isEqualTo("Target price must be greater than zero")
    }

    @Test
    fun `should reject a target price that exceeds the supported scale`() {
        val exception = assertThrows<IllegalArgumentException> {
            UpdateCryptoPriceTargetCommand.create("0.0000000000000000001")
        }

        assertThat(exception.message)
            .isEqualTo("Target price must have at most 20 integer digits and 18 fraction digits")
    }

    @Test
    fun `should reject a malformed target price`() {
        val exception = assertThrows<IllegalArgumentException> {
            UpdateCryptoPriceTargetCommand.create("1.2.3")
        }

        assertThat(exception.message).isEqualTo("Target price must be a valid decimal string")
    }

    @Test
    fun `should accept a target price at the integer and fraction digit limits`() {
        val targetPrice = "99999999999999999999.123456789012345678"

        val command = UpdateCryptoPriceTargetCommand.create(targetPrice)

        assertThat(command.targetPrice).isEqualByComparingTo(targetPrice)
    }

    @Test
    fun `should reject a target price with too many integer digits`() {
        val exception = assertThrows<IllegalArgumentException> {
            UpdateCryptoPriceTargetCommand.create("100000000000000000000")
        }

        assertThat(exception.message)
            .isEqualTo("Target price must have at most 20 integer digits and 18 fraction digits")
    }

    @Test
    fun `should reject invalid directly constructed command beyond the fraction digit limit`() {
        val exception = assertThrows<IllegalArgumentException> {
            UpdateCryptoPriceTargetCommand(BigDecimal("0.0000000000000000001"))
        }

        assertThat(exception.message)
            .isEqualTo("Target price must have at most 20 integer digits and 18 fraction digits")
    }
}
