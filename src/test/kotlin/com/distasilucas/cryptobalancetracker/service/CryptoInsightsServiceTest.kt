package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.util.*

class CryptoInsightsServiceTest {

    private val cryptoHoldingRepository = mockk<CryptoHoldingRepository>()
    private val cryptoService = mockk<CryptoService>()
    private val cryptoInsightsService = CryptoInsightsService(cryptoHoldingRepository, cryptoService)

    private val platform = PlatformEntity(
        UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
        "BINANCE",
        "CEX",
    )

    @Test
    fun `should aggregate holdings across platforms and return cryptos in USD balance order`() {
        val secondPlatform = PlatformEntity(
            UUID.fromString("223e4567-e89b-12d3-a456-426614174000"),
            "KRAKEN",
            "CEX",
        )

        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("bitcoin", 1, "0.5", platform),
            holding("bitcoin", 1, "0.25", secondPlatform),
            holding("ethereum", 1027, "2", platform),
            holding("tether", 825, "1500", platform),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("bitcoin", "ethereum", "tether"))
        } returns listOf(
            crypto("bitcoin", "BTC", "40000"),
            crypto("ethereum", "ETH", "3000"),
            crypto("tether", "USDT", "1"),
        )

        val result = cryptoInsightsService.retrieveTopCryptos()

        assertThat(result).containsExactly(
            TopCryptoBalanceResponse("BTC", BigDecimal("30000.00")),
            TopCryptoBalanceResponse("ETH", BigDecimal("6000.00")),
            TopCryptoBalanceResponse("USDT", BigDecimal("1500.00")),
        )
        verify(exactly = 1) { cryptoService.retrieveAllByIds(setOf("bitcoin", "ethereum", "tether")) }
    }

    @Test
    fun `should return at most ten cryptos`() {
        val ids = (1..11).map { "crypto-$it" }

        every {
            cryptoHoldingRepository.findAll()
        } returns ids.mapIndexed { index, id ->
            holding(id, index.toLong(), (index + 1).toString(), platform)
        }
        every {
            cryptoService.retrieveAllByIds(ids.toSet())
        } returns ids.mapIndexed { index, id ->
            crypto(id, "T${index + 1}", "1")
        }

        val result = cryptoInsightsService.retrieveTopCryptos()

        assertThat(result).hasSize(10)
        assertThat(result.first()).isEqualTo(TopCryptoBalanceResponse("T11", BigDecimal("11.00")))
        assertThat(result.last()).isEqualTo(TopCryptoBalanceResponse("T2", BigDecimal("2.00")))
    }

    @Test
    fun `should exclude holdings with missing crypto metadata or invalid prices`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("bitcoin", 1, "1", platform),
            holding("ethereum", 1027, "1", platform),
            holding("missing", 2, "1", platform),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("bitcoin", "ethereum", "missing"))
        } returns listOf(
            crypto("bitcoin", "BTC", "not-a-price"),
            crypto("ethereum", "ETH", "0"),
        )

        assertThat(cryptoInsightsService.retrieveTopCryptos()).isEmpty()
    }

    @Test
    fun `should return empty list without fetching metadata when there are no positive holdings`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        assertThat(cryptoInsightsService.retrieveTopCryptos()).isEmpty()
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return current prices and 24-hour changes ordered by percentage descending`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("ethereum", 1027, "2", platform),
            holding("bitcoin", 1, "0.5", platform),
            holding("bitcoin", 1, "0.25", platform),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("bitcoin", "ethereum"))
        } returns listOf(
            crypto("bitcoin", "BTC", "40000.125", change24h = -1.75),
            crypto("ethereum", "ETH", "3000.50", change24h = 3.25),
        )

        val result = cryptoInsightsService.retrieveCryptoChanges()

        assertThat(result).containsExactly(
            CryptoChangeResponse("ETH", BigDecimal("3000.50"), 3.25),
            CryptoChangeResponse("BTC", BigDecimal("40000.125"), -1.75),
        )
        verify(exactly = 1) { cryptoService.retrieveAllByIds(setOf("bitcoin", "ethereum")) }
    }

    @Test
    fun `should order crypto changes by ticker when percentage changes are equal`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("zeta", 3, "1", platform),
            holding("alpha", 4, "1", platform),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("zeta", "alpha"))
        } returns listOf(
            crypto("zeta", "ZED", "10.00", change24h = 1.5),
            crypto("alpha", "ADA", "0.50", change24h = 1.5),
        )

        assertThat(cryptoInsightsService.retrieveCryptoChanges()).containsExactly(
            CryptoChangeResponse("ADA", BigDecimal("0.50"), 1.5),
            CryptoChangeResponse("ZED", BigDecimal("10.00"), 1.5),
        )
    }

    @Test
    fun `should exclude cryptos with missing metadata or invalid prices from changes`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("bitcoin", 1, "1", platform),
            holding("ethereum", 1027, "1", platform),
            holding("missing", 2, "1", platform),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("bitcoin", "ethereum", "missing"))
        } returns listOf(
            crypto("bitcoin", "BTC", "not-a-price", change24h = 1.0),
            crypto("ethereum", "ETH", "0", change24h = 2.0),
        )

        assertThat(cryptoInsightsService.retrieveCryptoChanges()).isEmpty()
    }

    @Test
    fun `should return no changes without fetching metadata when there are no positive holdings`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        assertThat(cryptoInsightsService.retrieveCryptoChanges()).isEmpty()
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    private fun holding(
        coinGeckoId: String,
        coinMarketCapId: Long,
        quantity: String,
        platform: PlatformEntity,
    ) = CryptoHoldingEntity(
        coinGeckoId = coinGeckoId,
        coinMarketCapId = coinMarketCapId,
        holding = BigDecimal(quantity),
        platform = platform,
    )

    private fun crypto(
        coinGeckoId: String,
        symbol: String,
        price: String,
        change24h: Double = 0.0,
    ) = CryptoResponse(
        name = symbol,
        coingeckoId = coinGeckoId,
        symbol = symbol,
        image = null,
        price = price,
        priceChange = PriceChange(0.0, change24h, 0.0, 0.0),
        isStablecoin = false,
    )
}
