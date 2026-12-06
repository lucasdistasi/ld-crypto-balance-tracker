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
}
