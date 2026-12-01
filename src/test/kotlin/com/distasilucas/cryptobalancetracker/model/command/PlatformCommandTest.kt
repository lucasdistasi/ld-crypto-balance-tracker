package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.model.PlatformType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class PlatformCommandTest {

    @Test
    fun `should create command with valid platform details`() {
        val command = PlatformCommand("Binance", PlatformType.CEX)

        assertThat(command.name).isEqualTo("Binance")
        assertThat(command.type).isEqualTo(PlatformType.CEX)
    }

    @Test
    fun `should reject blank platform name`() {
        val exception = assertThrows<IllegalArgumentException> {
            PlatformCommand(" ", PlatformType.CEX)
        }

        assertThat(exception.message).isEqualTo("Platform name cannot be null or blank")
    }

    @Test
    fun `should reject platform name longer than 64 characters`() {
        val exception = assertThrows<IllegalArgumentException> {
            PlatformCommand("a".repeat(65), PlatformType.CEX)
        }

        assertThat(exception.message).isEqualTo("Platform name must be between 1 and 64 characters")
    }

    @Test
    fun `should reject platform name with invalid characters`() {
        val exception = assertThrows<IllegalArgumentException> {
            PlatformCommand("Coinbase!", PlatformType.CEX)
        }

        assertThat(exception.message).isEqualTo("Platform name contains invalid characters")
    }
}
