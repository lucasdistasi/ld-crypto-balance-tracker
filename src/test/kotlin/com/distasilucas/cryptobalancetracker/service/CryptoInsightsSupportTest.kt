package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.UUID

class CryptoInsightsSupportTest {

    private val cryptoServiceMock = mockk<CryptoService>()
    private val cryptoInsightsSupport = CryptoInsightsSupport(cryptoServiceMock)
    private val platformEntity = PlatformEntity(
        UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
        "BINANCE",
        "CEX",
    )

    @Test
    fun `should retain only positive holdings in their original order`() {
        val holdings = listOf(
            holding("bitcoin", "1"),
            holding("ethereum", "0"),
            holding("solana", "2"),
            holding("tether", "-1"),
        )

        val result = cryptoInsightsSupport.positiveHoldings(holdings, "support test")

        assertThat(result).containsExactly(holdings[0], holdings[2])
    }

    @Test
    fun `should return only positive prices and mark missing and non-positive cryptos as unpriced`() {
        val cryptoIds = setOf("bitcoin", "zero", "negative", "missing")
        val bitcoin = crypto("bitcoin", "50000")
        val zero = crypto("zero", "0")
        val negative = crypto("negative", "-1")

        every { cryptoServiceMock.retrieveAllByIds(cryptoIds) } returns listOf(bitcoin, zero, negative)

        val result = cryptoInsightsSupport.retrieveCryptoPricing(cryptoIds, "support test")

        assertThat(result.cryptosById).containsExactlyInAnyOrderEntriesOf(
            mapOf(
                "bitcoin" to bitcoin,
                "zero" to zero,
                "negative" to negative,
            ),
        )
        assertThat(result.usdPricesByCryptoId).containsExactlyEntriesOf(
            mapOf("bitcoin" to BigDecimal("50000")),
        )
        assertThat(result.unpricedCryptoIds).containsExactlyInAnyOrder("zero", "negative", "missing")
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(cryptoIds) }
    }

    @Test
    fun `should include partial valuation metadata only when there are unpriced cryptos`() {
        assertThat(cryptoInsightsSupport.valuationMetadata(0)).isNull()
        assertThat(cryptoInsightsSupport.valuationMetadata(2)?.complete).isFalse()
        assertThat(cryptoInsightsSupport.valuationMetadata(2)?.unpricedCryptoCount).isEqualTo(2)
    }

    @Test
    fun `should round allocation percentages to two decimals using half up rounding`() {
        val result = cryptoInsightsSupport.calculateAllocationPercentage(
            totalBalance = BigDecimal("32"),
            allocatedBalance = BigDecimal.ONE,
        )

        assertThat(result).isEqualTo(3.13)
    }

    private fun holding(coingeckoId: String, quantity: String) = CryptoHoldingEntity(
        coinGeckoId = coingeckoId,
        coinMarketCapId = 1L,
        holding = BigDecimal(quantity),
        platform = platformEntity,
    )

    private fun crypto(coingeckoId: String, usdPrice: String) = CryptoResponse(
        name = coingeckoId,
        coingeckoId = coingeckoId,
        symbol = coingeckoId.uppercase(),
        image = null,
        price = Price(usd = BigDecimal(usdPrice), btc = null),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = false,
    )
}
