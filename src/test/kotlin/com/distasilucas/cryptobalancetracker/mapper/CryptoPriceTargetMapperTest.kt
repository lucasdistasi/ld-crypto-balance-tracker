package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.model.CryptoPriceTarget
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTargetCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetCurrentPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.math.BigDecimal
import java.util.UUID

class CryptoPriceTargetMapperTest {

    private val targetId = UUID.fromString("8c2c82e3-1d07-4d6c-bd78-071e265c5c3c")

    @Test
    fun `should map create request to command`() {
        val request = CreateCryptoPriceTargetRequest(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            targetPrice = "100000.00",
        )

        assertThat(request.toCommand()).isEqualTo(
            CreateCryptoPriceTargetCommand(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                targetPrice = BigDecimal("100000.00"),
            )
        )
    }

    @Test
    fun `should map update request to command`() {
        val request = UpdateCryptoPriceTargetRequest(targetPrice = "120000.00")

        assertThat(request.toCommand()).isEqualTo(UpdateCryptoPriceTargetCommand(BigDecimal("120000.00")))
    }

    @Test
    fun `should map model to enriched response with signed changes`() {
        val target = CryptoPriceTarget(
            id = targetId,
            crypto = crypto(),
            targetPrice = BigDecimal("10.000000000000000000"),
            currentPriceUsd = BigDecimal("5.000000000000000000"),
            currentPriceBtc = BigDecimal.ONE,
            changeToTargetUsd = BigDecimal("5.000000000000000000"),
            changeToTargetPercentage = 100.0,
            usdPriceAvailable = true,
        )

        assertThat(target.toResponse()).isEqualTo(
            CryptoPriceTargetResponse(
                id = targetId,
                crypto = CryptoPriceTargetCryptoResponse(
                    coinGeckoId = "bitcoin",
                    coinMarketCapId = 1L,
                    name = "Bitcoin",
                    symbol = "BTC",
                    image = "https://example.com/bitcoin.png",
                    price = CryptoPriceTargetCurrentPriceResponse(
                        usd = BigDecimal("5.000000000000000000"),
                        btc = BigDecimal.ONE,
                    ),
                ),
                targetPrice = CryptoPriceTargetValueResponse(BigDecimal("10.000000000000000000")),
                changeToTarget = CryptoPriceTargetChangeResponse(BigDecimal("5.000000000000000000"), 100.0),
            )
        )
    }

    @Test
    fun `should map unavailable valuation to null amounts and status marker`() {
        val target = CryptoPriceTarget(
            id = targetId,
            crypto = crypto(),
            targetPrice = BigDecimal("5"),
            currentPriceUsd = null,
            changeToTargetUsd = null,
            changeToTargetPercentage = null,
            usdPriceAvailable = false,
        )

        assertThat(target.toResponse()).isEqualTo(
            CryptoPriceTargetResponse(
                id = targetId,
                crypto = CryptoPriceTargetCryptoResponse(
                    coinGeckoId = "bitcoin",
                    coinMarketCapId = 1L,
                    name = "Bitcoin",
                    symbol = "BTC",
                    image = "https://example.com/bitcoin.png",
                    price = CryptoPriceTargetCurrentPriceResponse(null),
                    valuationStatus = CryptoValuationStatus.UNAVAILABLE,
                ),
                targetPrice = CryptoPriceTargetValueResponse(BigDecimal("5")),
                changeToTarget = CryptoPriceTargetChangeResponse(null, null),
            )
        )
    }

    @Test
    fun `should not map an unpersisted model without an ID to a response`() {
        val target = CryptoPriceTarget(
            id = null,
            crypto = crypto(),
            targetPrice = BigDecimal("100000"),
            currentPriceUsd = BigDecimal("95000"),
            changeToTargetUsd = BigDecimal("5000"),
            changeToTargetPercentage = 5.26,
            usdPriceAvailable = true,
        )

        val exception = assertThrows<IllegalArgumentException> {
            target.toResponse()
        }

        assertThat(exception.message).isEqualTo("Persisted crypto price target must have an ID")
    }

    private fun crypto() = CryptoPriceTargetCrypto(
        coinGeckoId = "bitcoin",
        coinMarketCapId = 1L,
        name = "Bitcoin",
        symbol = "BTC",
        image = "https://example.com/bitcoin.png",
    )
}
