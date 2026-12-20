package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.DateBalanceEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.external.crypto.TopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryBalancesResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryChange24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryCurrencyChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryPercentageChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformerResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PortfolioInsightsServiceTest {

    private val clockMock = Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC)
    private val cryptoServiceMock = mockk<CryptoService>()
    private val dateBalanceRepositoryMock = mockk<DateBalanceRepository>()
    private val cryptoInsightsSupportMock = createCryptoInsightsSupportMock(cryptoServiceMock)
    private val cryptoHoldingRepositoryMock = mockk<CryptoHoldingRepository>()
    private val portfolioInsightsService = PortfolioInsightsService(
        clockMock,
        cryptoServiceMock,
        dateBalanceRepositoryMock,
        cryptoInsightsSupportMock,
        cryptoHoldingRepositoryMock,
    )
    private val platform = PlatformEntity(
        UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
        "BINANCE",
        "CEX",
    )

    @Test
    fun `should return summary using stored total and aggregate stablecoin liquidity`() {
        val today = LocalDate.now(clockMock)
        val yesterday = today.minusDays(1)
        val holdings = listOf(
            holding("bitcoin", 1, "0.1", platform),
            holding("tether", 825, "60", platform),
            holding("tether", 825, "40", PlatformEntity(UUID.randomUUID(), "LEDGER", "WALLET")),
            holding("solana", 5426, "2", platform),
            holding("ethereum", 1027, "1", platform),
        )
        val ids = setOf("bitcoin", "tether", "solana", "ethereum")
        val solana = crypto("solana", "SOL", BigDecimal("142.50"), 5.65, btc = BigDecimal("0.0035625"))
            .copy(name = "Solana", image = "https://example.com/sol.png")
        val ethereum = crypto("ethereum", "ETH", BigDecimal("3120.40"), -1.42, btc = BigDecimal("0.07801"))
            .copy(name = "Ethereum", image = "https://example.com/eth.png")

        every { cryptoHoldingRepositoryMock.findAll() } returns holdings
        every { cryptoServiceMock.retrieveAllByIds(ids) } returns listOf(
            crypto("bitcoin", "BTC", BigDecimal("50000")),
            crypto("tether", "USDT", BigDecimal("1.00")).copy(name = "Tether", stablecoin = true),
            solana,
            ethereum,
        )
        every { cryptoServiceMock.retrieveTopPerformers24h(ids) } returns TopPerformers24hResponse(solana, ethereum)
        every {
            dateBalanceRepositoryMock.findByDate(today)
        } returns DateBalanceEntity(
            date = today,
            balance = BigDecimal("320.10"),
            btcBalance = BigDecimal("0.12345678"),
        )
        every {
            dateBalanceRepositoryMock.findByDate(yesterday)
        } returns DateBalanceEntity(
            date = yesterday,
            balance = BigDecimal("295.10"),
            btcBalance = BigDecimal("0.1"),
        )

        val result = portfolioInsightsService.retrieveInsightsSummary()

        assertThat(result).isEqualTo(
            InsightsSummaryResponse(
                balances = SummaryBalancesResponse(
                    total = SummaryTotalBalanceResponse(
                        usd = BigDecimal("320.10"),
                        btc = BigDecimal("0.12345678"),
                    ),
                    liquidity = BigDecimal("100.00"),
                ),
                change24h = SummaryChange24hResponse(
                    usd = SummaryCurrencyChangeResponse(amount = BigDecimal("25.00"), percentage = 8.47),
                    btc = SummaryCurrencyChangeResponse(amount = BigDecimal("0.02345678"), percentage = 23.46),
                ),
                topPerformers24h = SummaryTopPerformers24hResponse(
                    best = SummaryTopPerformerResponse(
                        id = "solana",
                        name = "Solana",
                        symbol = "SOL",
                        image = "https://example.com/sol.png",
                        price = CryptoInsightsPriceResponse(BigDecimal("142.50"), BigDecimal("0.0035625")),
                        change24h = SummaryPercentageChangeResponse(5.65),
                    ),
                    worst = SummaryTopPerformerResponse(
                        id = "ethereum",
                        name = "Ethereum",
                        symbol = "ETH",
                        image = "https://example.com/eth.png",
                        price = CryptoInsightsPriceResponse(BigDecimal("3120.40"), BigDecimal("0.07801")),
                        change24h = SummaryPercentageChangeResponse(-1.42),
                    ),
                ),
            ),
        )
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(ids) }
        verify(exactly = 1) { cryptoServiceMock.retrieveTopPerformers24h(ids) }
    }

    @Test
    fun `should return zero balances and null changes and performers for an empty portfolio`() {
        val today = LocalDate.now(clockMock)
        val yesterday = today.minusDays(1)

        every { cryptoHoldingRepositoryMock.findAll() } returns emptyList()
        every { dateBalanceRepositoryMock.findByDate(today) } returns null
        every { dateBalanceRepositoryMock.findByDate(yesterday) } returns null

        val result = portfolioInsightsService.retrieveInsightsSummary()

        assertThat(result).isEqualTo(
            InsightsSummaryResponse(
                balances = SummaryBalancesResponse(
                    total = SummaryTotalBalanceResponse(usd = BigDecimal.ZERO, btc = BigDecimal.ZERO),
                    liquidity = BigDecimal.ZERO,
                ),
                change24h = SummaryChange24hResponse(usd = null, btc = null),
                topPerformers24h = SummaryTopPerformers24hResponse(best = null, worst = null),
            ),
        )
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
        verify(exactly = 0) { cryptoServiceMock.retrieveTopPerformers24h(any()) }
    }

    @Test
    fun `should return null change when yesterday balance is missing`() {
        val today = LocalDate.now(clockMock)
        val id = setOf("bitcoin")

        every { cryptoHoldingRepositoryMock.findAll() } returns listOf(holding("bitcoin", 1, "1", platform))
        every { cryptoServiceMock.retrieveAllByIds(id) } returns listOf(crypto("bitcoin", "BTC", BigDecimal("50000")))
        every {
            cryptoServiceMock.retrieveTopPerformers24h(id)
        } returns TopPerformers24hResponse(best = null, worst = null)
        every {
            dateBalanceRepositoryMock.findByDate(today)
        } returns DateBalanceEntity(
            date = today,
            balance = BigDecimal("50000"),
            btcBalance = BigDecimal("1"),
        )
        every { dateBalanceRepositoryMock.findByDate(today.minusDays(1)) } returns null

        val result = portfolioInsightsService.retrieveInsightsSummary()

        assertThat(result.balances.total.usd).isEqualByComparingTo(BigDecimal("50000"))
        assertThat(result.balances.total.btc).isEqualByComparingTo(BigDecimal.ONE)
        assertThat(result.change24h.usd).isNull()
        assertThat(result.change24h.btc).isNull()
    }

    @Test
    fun `should return partial total and null liquidity when stablecoin price is unavailable`() {
        val today = LocalDate.now(clockMock)
        val yesterday = today.minusDays(1)
        val ids = setOf("bitcoin", "tether")

        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1, "0.1", platform),
            holding("tether", 825, "100", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(ids)
        } returns listOf(
            crypto("bitcoin", "BTC", BigDecimal("50000"), btc = BigDecimal("0.5")),
            crypto("tether", "USDT", BigDecimal("0")).copy(name = "Tether", stablecoin = true),
        )
        every {
            cryptoServiceMock.retrieveTopPerformers24h(ids)
        } returns TopPerformers24hResponse(best = null, worst = null)
        every { dateBalanceRepositoryMock.findByDate(today) } returns null
        every { dateBalanceRepositoryMock.findByDate(yesterday) } returns null

        val result = portfolioInsightsService.retrieveInsightsSummary()

        assertThat(result.balances.total.usd).isEqualByComparingTo(BigDecimal("5000"))
        assertThat(result.balances.total.btc).isEqualByComparingTo(BigDecimal("0.05"))
        assertThat(result.change24h.btc).isNull()
        assertThat(result.balances.liquidity).isNull()
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
    }

    private fun holding(
        coinGeckoId: String,
        coinMarketCapId: Long,
        quantity: String,
        platform: PlatformEntity,
        id: UUID = UUID.randomUUID(),
    ) = CryptoHoldingEntity(
        id = id,
        coinGeckoId = coinGeckoId,
        coinMarketCapId = coinMarketCapId,
        holding = BigDecimal(quantity),
        platform = platform,
    )

    private fun crypto(
        coinGeckoId: String,
        symbol: String,
        price: BigDecimal,
        change24h: Double = 0.0,
        btc: BigDecimal? = null,
    ) = CryptoResponse(
        name = symbol,
        coingeckoId = coinGeckoId,
        symbol = symbol,
        image = null,
        price = Price(usd = price, btc = btc),
        priceChange = PriceChange(0.0, change24h, 0.0, 0.0),
        stablecoin = false,
    )
}
