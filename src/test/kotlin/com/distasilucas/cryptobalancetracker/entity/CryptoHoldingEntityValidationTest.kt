package com.distasilucas.cryptobalancetracker.entity

import jakarta.validation.Validation
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.math.BigDecimal

class CryptoHoldingEntityValidationTest {

    @Test
    fun `should accept a positive holding`() {
        val violations = validateHolding("0.000000000000000001")

        assertThat(violations).isEmpty()
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-0.000000000000000001"])
    fun `should reject a zero or negative holding`(holding: String) {
        val violations = validateHolding(holding)

        assertThat(violations).hasSize(1)
        assertThat(violations.single().propertyPath.toString()).isEqualTo("holding")
    }

    private fun validateHolding(holding: String) =
        Validation.buildDefaultValidatorFactory().use { factory ->
            factory.validator.validate(
                CryptoHoldingEntity(
                    coinGeckoId = "bitcoin",
                    coinMarketCapId = 1L,
                    holding = BigDecimal(holding),
                    platform = PlatformEntity("BINANCE", "CEX"),
                )
            )
        }
}
