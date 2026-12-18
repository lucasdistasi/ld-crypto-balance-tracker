package com.distasilucas.cryptobalancetracker.model.response

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper
import java.math.BigDecimal
import java.util.UUID

class NormalizedBigDecimalSerializationTest {

    private val objectMapper = JsonMapper.builder().build()

    @Test
    fun `should serialize balance amounts as normalized json strings when values have trailing zeros`() {
        val response = BalanceSummaryResponse(
            balance = BigDecimal("1.00"),
            netChange24h = BigDecimal("1000.000"),
            percentChange24h = 8.47,
        )

        val json = objectMapper.readTree(objectMapper.writeValueAsString(response))

        assertThat(json["balance"].isString).isTrue()
        assertThat(json["balance"].stringValue()).isEqualTo("1")
        assertThat(json["netChange24h"].isString).isTrue()
        assertThat(json["netChange24h"].stringValue()).isEqualTo("1000")
        assertThat(json["percentChange24h"].isNumber).isTrue()
    }

    @Test
    fun `should serialize crypto amounts without rounding and in plain notation when values use trailing zeros or scientific notation`() {
        val holding = CryptoHoldingResponse(
            id = UUID.fromString("00000000-0000-0000-0000-000000000001"),
            coinGeckoId = "ethereum",
            coinMarketCapId = 1027,
            holding = BigDecimal("0.12345600"),
            platformId = UUID.fromString("00000000-0000-0000-0000-000000000002"),
        )
        val price = CryptoPriceTargetCurrentPriceResponse(BigDecimal("1E-8"))
        val zeroBalance = TopCryptoBalanceResponse("BTC", BigDecimal.ZERO)

        val holdingJson = objectMapper.readTree(objectMapper.writeValueAsString(holding))
        val priceJson = objectMapper.readTree(objectMapper.writeValueAsString(price))
        val zeroJson = objectMapper.readTree(objectMapper.writeValueAsString(zeroBalance))

        assertThat(holdingJson["holding"].isString).isTrue()
        assertThat(holdingJson["holding"].stringValue()).isEqualTo("0.123456")
        assertThat(priceJson["usd"].isString).isTrue()
        assertThat(priceJson["usd"].stringValue()).isEqualTo("0.00000001")
        assertThat(zeroJson["balance"].isString).isTrue()
        assertThat(zeroJson["balance"].stringValue()).isEqualTo("0")

        val preciseUsd = CryptoDistributionBalanceResponse(BigDecimal("1.234567890123"))
        val preciseUsdJson = objectMapper.readTree(objectMapper.writeValueAsString(preciseUsd))
        assertThat(preciseUsdJson["usd"].isString).isTrue()
        assertThat(preciseUsdJson["usd"].stringValue()).isEqualTo("1.234567890123")
    }

    @Test
    fun `should preserve null for nullable monetary fields when values are absent`() {
        val response = CryptoPriceTargetChangeResponse(usd = null, percentage = null)

        val json = objectMapper.readTree(objectMapper.writeValueAsString(response))

        assertThat(json["usd"].isNull).isTrue()
        assertThat(json["percentage"].isNull).isTrue()
    }
}
