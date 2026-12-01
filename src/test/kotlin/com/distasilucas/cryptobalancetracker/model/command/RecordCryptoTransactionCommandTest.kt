package com.distasilucas.cryptobalancetracker.model.command

import com.distasilucas.cryptobalancetracker.model.TransactionType
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

class RecordCryptoTransactionCommandTest {

    @ParameterizedTest
    @ValueSource(strings = ["0", "-0.1"])
    fun `should reject command when base quantity is non-positive`(baseQuantity: String) {
        val exception = assertThrows<IllegalArgumentException> {
            validCommand(baseQuantity = BigDecimal(baseQuantity))
        }

        assertThat(exception.message).isEqualTo("Base quantity must be greater than zero")
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-0.1"])
    fun `should reject command when quote amount is non-positive`(quoteAmount: String) {
        val exception = assertThrows<IllegalArgumentException> {
            validCommand(quoteAmount = BigDecimal(quoteAmount))
        }

        assertThat(exception.message).isEqualTo("Quote amount must be greater than zero")
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-0.1"])
    fun `should reject command when unit price is non-positive`(unitPrice: String) {
        val exception = assertThrows<IllegalArgumentException> {
            validCommand(unitPrice = BigDecimal(unitPrice))
        }

        assertThat(exception.message).isEqualTo("Unit price must be greater than zero")
    }

    @Test
    fun `should reject invalid crypto references`() {
        val blankCoinGeckoId = assertThrows<IllegalArgumentException> {
            CryptoReference(" ", 1L)
        }
        val nonPositiveCoinMarketCapId = assertThrows<IllegalArgumentException> {
            CryptoReference("bitcoin", 0L)
        }

        assertThat(blankCoinGeckoId.message).isEqualTo("CoinGecko ID cannot be null or blank")
        assertThat(nonPositiveCoinMarketCapId.message).isEqualTo("CoinMarketCap ID must be a positive number")
    }

    @Test
    fun `should reject invalid idempotency keys`() {
        val blankKey = assertThrows<IllegalArgumentException> {
            validCommand(idempotencyKey = " ")
        }
        val oversizedKey = assertThrows<IllegalArgumentException> {
            validCommand(idempotencyKey = "x".repeat(256))
        }

        assertThat(blankKey.message).isEqualTo("Header Idempotency-Key cannot be null or blank")
        assertThat(oversizedKey.message).isEqualTo("Header Idempotency-Key must be at most 255 characters")
    }

    @Test
    fun `should reject nullable request values when creating a command`() {
        val exception = assertThrows<IllegalArgumentException> {
            RecordCryptoTransactionCommand.create(
                idempotencyKey = "command-test-key",
                crypto = CryptoReference("bitcoin", 1L),
                baseQuantity = null,
                platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
                quoteAmount = BigDecimal("25000"),
                occurredAt = LocalDateTime.now().minusDays(1),
                side = TransactionType.BUY,
                stablecoin = CryptoReference("tether", 825L),
                unitPrice = BigDecimal("50000"),
                fee = null,
            )
        }

        assertThat(exception.message).isEqualTo("Base quantity cannot be null")
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-0.1"])
    fun `should reject fee when amount is non-positive`(amount: String) {
        val exception = assertThrows<IllegalArgumentException> {
            FeeCommand(
                amount = BigDecimal(amount),
                asset = CryptoReference("bitcoin", 1L),
                deductedFromReceivedAmount = true,
            )
        }

        assertThat(exception.message).isEqualTo("Fee amount must be greater than zero")
    }

    private fun validCommand(
        idempotencyKey: String = "command-test-key",
        baseQuantity: BigDecimal = BigDecimal("0.5"),
        quoteAmount: BigDecimal = BigDecimal("25000"),
        unitPrice: BigDecimal = BigDecimal("50000"),
    ) = RecordCryptoTransactionCommand(
        idempotencyKey = idempotencyKey,
        crypto = CryptoReference("bitcoin", 1L),
        baseQuantity = baseQuantity,
        platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
        quoteAmount = quoteAmount,
        occurredAt = LocalDateTime.of(2025, 10, 14, 12, 0),
        side = TransactionType.BUY,
        stablecoin = CryptoReference("tether", 825L),
        unitPrice = unitPrice,
        fee = null,
    )
}
