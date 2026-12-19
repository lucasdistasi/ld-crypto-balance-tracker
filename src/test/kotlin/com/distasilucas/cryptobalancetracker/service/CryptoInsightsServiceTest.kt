package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.DateBalanceEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.external.crypto.TopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoPriceChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionOthersResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightUsdValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformsOthersInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformBalanceInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformCryptosOthersInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionOthersResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionPlatformResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryBalancesResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryChange24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryCurrencyChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryPercentageChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformerResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.*

class CryptoInsightsServiceTest {

    private val cryptoHoldingRepository = mockk<CryptoHoldingRepository>()
    private val cryptoService = mockk<CryptoService>()
    private val platformService = mockk<PlatformService>()
    private val dateBalanceRepository = mockk<DateBalanceRepository>()
    private val clock = Clock.fixed(Instant.parse("2026-12-06T12:00:00Z"), ZoneOffset.UTC)
    private val cryptoInsightsService = CryptoInsightsService(
        cryptoHoldingRepository,
        cryptoService,
        platformService,
        dateBalanceRepository,
        clock,
    )

    private val platform = PlatformEntity(
        UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
        "BINANCE",
        "CEX",
    )

    @Test
    fun `should return summary using stored total and aggregate stablecoin liquidity`() {
        val today = LocalDate.now(clock)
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

        every { cryptoHoldingRepository.findAll() } returns holdings
        every { cryptoService.retrieveAllByIds(ids) } returns listOf(
            crypto("bitcoin", "BTC", BigDecimal("50000")),
            crypto("tether", "USDT", BigDecimal("1.00")).copy(name = "Tether", stablecoin = true),
            solana,
            ethereum,
        )
        every { cryptoService.retrieveTopPerformers24h(ids) } returns TopPerformers24hResponse(solana, ethereum)
        every {
            dateBalanceRepository.findByDate(today)
        } returns DateBalanceEntity(
            date = today,
            balance = BigDecimal("320.10"),
            btcBalance = BigDecimal("0.12345678"),
        )
        every {
            dateBalanceRepository.findByDate(yesterday)
        } returns DateBalanceEntity(
            date = yesterday,
            balance = BigDecimal("295.10"),
            btcBalance = BigDecimal("0.1"),
        )

        val result = cryptoInsightsService.retrieveInsightsSummary()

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
        verify(exactly = 1) { cryptoService.retrieveAllByIds(ids) }
        verify(exactly = 1) { cryptoService.retrieveTopPerformers24h(ids) }
    }

    @Test
    fun `should return zero balances and null changes and performers for an empty portfolio`() {
        val today = LocalDate.now(clock)
        val yesterday = today.minusDays(1)

        every { cryptoHoldingRepository.findAll() } returns emptyList()
        every { dateBalanceRepository.findByDate(today) } returns null
        every { dateBalanceRepository.findByDate(yesterday) } returns null

        val result = cryptoInsightsService.retrieveInsightsSummary()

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
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
        verify(exactly = 0) { cryptoService.retrieveTopPerformers24h(any()) }
    }

    @Test
    fun `should return null change when yesterday balance is missing`() {
        val today = LocalDate.now(clock)
        val id = setOf("bitcoin")

        every { cryptoHoldingRepository.findAll() } returns listOf(holding("bitcoin", 1, "1", platform))
        every { cryptoService.retrieveAllByIds(id) } returns listOf(crypto("bitcoin", "BTC", BigDecimal("50000")))
        every {
            cryptoService.retrieveTopPerformers24h(id)
        } returns TopPerformers24hResponse(best = null, worst = null)
        every {
            dateBalanceRepository.findByDate(today)
        } returns DateBalanceEntity(
            date = today,
            balance = BigDecimal("50000"),
            btcBalance = BigDecimal("1"),
        )
        every { dateBalanceRepository.findByDate(today.minusDays(1)) } returns null

        val result = cryptoInsightsService.retrieveInsightsSummary()

        assertThat(result.balances.total.usd).isEqualByComparingTo(BigDecimal("50000"))
        assertThat(result.balances.total.btc).isEqualByComparingTo(BigDecimal.ONE)
        assertThat(result.change24h.usd).isNull()
        assertThat(result.change24h.btc).isNull()
    }

    @Test
    fun `should return partial total and null liquidity when stablecoin price is unavailable`() {
        val today = LocalDate.now(clock)
        val yesterday = today.minusDays(1)
        val ids = setOf("bitcoin", "tether")

        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("bitcoin", 1, "0.1", platform),
            holding("tether", 825, "100", platform),
        )
        every {
            cryptoService.retrieveAllByIds(ids)
        } returns listOf(
            crypto("bitcoin", "BTC", BigDecimal("50000"), btc = BigDecimal("0.5")),
            crypto("tether", "USDT", BigDecimal("0")).copy(name = "Tether", stablecoin = true),
        )
        every {
            cryptoService.retrieveTopPerformers24h(ids)
        } returns TopPerformers24hResponse(best = null, worst = null)
        every { dateBalanceRepository.findByDate(today) } returns null
        every { dateBalanceRepository.findByDate(yesterday) } returns null

        val result = cryptoInsightsService.retrieveInsightsSummary()

        assertThat(result.balances.total.usd).isEqualByComparingTo(BigDecimal("5000"))
        assertThat(result.balances.total.btc).isEqualByComparingTo(BigDecimal("0.05"))
        assertThat(result.change24h.btc).isNull()
        assertThat(result.balances.liquidity).isNull()
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
    }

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
            crypto("bitcoin", "BTC", BigDecimal("40000")),
            crypto("ethereum", "ETH", BigDecimal("3000")),
            crypto("tether", "USDT", BigDecimal("1")),
        )

        val result = cryptoInsightsService.retrieveTopCryptos()

        assertThat(result.cryptos).containsExactly(
            TopCryptoBalanceResponse("BTC", BigDecimal("30000.00")),
            TopCryptoBalanceResponse("ETH", BigDecimal("6000")),
            TopCryptoBalanceResponse("USDT", BigDecimal("1500")),
        )
        assertThat(result.valuation).isNull()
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
            crypto(id, "T${index + 1}", BigDecimal("1"))
        }

        val result = cryptoInsightsService.retrieveTopCryptos()

        assertThat(result.cryptos).hasSize(10)
        assertThat(result.cryptos.first()).isEqualTo(TopCryptoBalanceResponse("T11", BigDecimal("11")))
        assertThat(result.cryptos.last()).isEqualTo(TopCryptoBalanceResponse("T2", BigDecimal("2")))
    }

    @Test
    fun `should exclude holdings with missing crypto metadata or non-positive prices`() {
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
            crypto("bitcoin", "BTC", BigDecimal("0")),
            crypto("ethereum", "ETH", BigDecimal("0")),
        )

        val result = cryptoInsightsService.retrieveTopCryptos()

        assertThat(result.cryptos).isEmpty()
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 3))
    }

    @Test
    fun `should return empty list without fetching metadata when there are no positive holdings`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        assertThat(cryptoInsightsService.retrieveTopCryptos().cryptos).isEmpty()
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should aggregate all crypto insights and return partial valuation when metadata or price is unavailable`() {
        val secondPlatform = PlatformEntity(
            UUID.fromString("223e4567-e89b-12d3-a456-426614174000"),
            "KRAKEN",
            "CEX",
        )
        val cryptoIds = setOf("bitcoin", "ethereum", "tether", "missing", "invalid", "zero-price")

        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("bitcoin", 1, "0.1", platform),
            holding("bitcoin", 1, "0.2", secondPlatform),
            holding("ethereum", 1027, "2", platform),
            holding("tether", 825, "1500", platform),
            holding("missing", 2, "5", platform),
            holding("invalid", 3, "4", platform),
            holding("zero-price", 5, "1", platform),
            holding("zero", 4, "0", platform),
        )
        every {
            cryptoService.retrieveAllByIds(cryptoIds)
        } returns listOf(
            crypto("bitcoin", "BTC", BigDecimal("100000")).copy(name = "Bitcoin", image = "https://example.com/bitcoin.png"),
            crypto("ethereum", "ETH", BigDecimal("3000"), btc = BigDecimal("0.075")).copy(name = "Ethereum"),
            crypto("tether", "USDT", BigDecimal("1")).copy(name = "Tether", stablecoin = true),
            crypto("invalid", "BAD", BigDecimal("0"), change24h = 1.5)
                .copy(
                    name = "Invalid Coin",
                    priceChange = PriceChange(0.0, 1.5, -0.5, 3.2),
                ),
            crypto("zero-price", "ZERO", BigDecimal("0")).copy(name = "Zero Price"),
        )

        val result = cryptoInsightsService.retrieveAllCryptoInsights()

        assertThat(result).isEqualTo(
            AllCryptoInsightsResponse(
                balances = CryptoInsightsBalanceResponse(BigDecimal("37500.0")),
                valuation = CryptoInsightsValuationResponse(complete = false, unpricedCryptoCount = 3),
                cryptos = listOf(
                    AllCryptoInsightResponse(
                        coingeckoId = "bitcoin",
                        name = "Bitcoin",
                        symbol = "BTC",
                        image = "https://example.com/bitcoin.png",
                        quantity = BigDecimal("0.3"),
                        price = CryptoInsightPriceResponse(BigDecimal("100000")),
                        balances = CryptoInsightUsdValueResponse(BigDecimal("30000.0")),
                        allocationPercentage = 80.0,
                        priceChange = AllCryptoPriceChangeResponse(0.0, 0.0, 0.0),
                        valuationStatus = null,
                    ),
                    AllCryptoInsightResponse(
                        coingeckoId = "ethereum",
                        name = "Ethereum",
                        symbol = "ETH",
                        image = null,
                        quantity = BigDecimal("2"),
                        price = CryptoInsightPriceResponse(BigDecimal("3000"), BigDecimal("0.075")),
                        balances = CryptoInsightUsdValueResponse(BigDecimal("6000")),
                        allocationPercentage = 16.0,
                        priceChange = AllCryptoPriceChangeResponse(0.0, 0.0, 0.0),
                        valuationStatus = null,
                    ),
                    AllCryptoInsightResponse(
                        coingeckoId = "tether",
                        name = "Tether",
                        symbol = "USDT",
                        image = null,
                        quantity = BigDecimal("1500"),
                        price = CryptoInsightPriceResponse(BigDecimal("1")),
                        balances = CryptoInsightUsdValueResponse(BigDecimal("1500")),
                        allocationPercentage = 4.0,
                        priceChange = AllCryptoPriceChangeResponse(0.0, 0.0, 0.0),
                        valuationStatus = null,
                    ),
                    AllCryptoInsightResponse(
                        coingeckoId = "missing",
                        name = null,
                        symbol = null,
                        image = null,
                        quantity = BigDecimal("5"),
                        price = CryptoInsightPriceResponse(null),
                        balances = CryptoInsightUsdValueResponse(null),
                        allocationPercentage = null,
                        priceChange = null,
                        valuationStatus = CryptoValuationStatus.UNAVAILABLE,
                    ),
                    AllCryptoInsightResponse(
                        coingeckoId = "invalid",
                        name = "Invalid Coin",
                        symbol = "BAD",
                        image = null,
                        quantity = BigDecimal("4"),
                        price = CryptoInsightPriceResponse(null),
                        balances = CryptoInsightUsdValueResponse(null),
                        allocationPercentage = null,
                        priceChange = AllCryptoPriceChangeResponse(1.5, -0.5, 3.2),
                        valuationStatus = CryptoValuationStatus.UNAVAILABLE,
                    ),
                    AllCryptoInsightResponse(
                        coingeckoId = "zero-price",
                        name = "Zero Price",
                        symbol = "ZERO",
                        image = null,
                        quantity = BigDecimal("1"),
                        price = CryptoInsightPriceResponse(null),
                        balances = CryptoInsightUsdValueResponse(null),
                        allocationPercentage = null,
                        priceChange = AllCryptoPriceChangeResponse(0.0, 0.0, 0.0),
                        valuationStatus = CryptoValuationStatus.UNAVAILABLE,
                    ),
                ),
            ),
        )
        verify(exactly = 1) { cryptoService.retrieveAllByIds(cryptoIds) }
    }

    @Test
    fun `should return complete zero balance when there are no positive crypto holdings`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        assertThat(cryptoInsightsService.retrieveAllCryptoInsights()).isEqualTo(
            AllCryptoInsightsResponse(
                balances = CryptoInsightsBalanceResponse(BigDecimal.ZERO),
                cryptos = emptyList(),
            ),
        )
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return the top ten cryptos and aggregate the remaining cryptos`() {
        val ids = (1..11).map { "crypto-$it" }

        every {
            cryptoHoldingRepository.findAll()
        } returns ids.mapIndexed { index, id ->
            holding(id, index.toLong() + 1, (index + 1).toString(), platform)
        }
        every {
            cryptoService.retrieveAllByIds(ids.toSet())
        } returns ids.mapIndexed { index, id ->
            val number = index + 1
            crypto(id, "T$number", BigDecimal("1")).copy(name = "Crypto $number")
        }

        val result = cryptoInsightsService.retrieveCryptoDistribution()

        assertThat(result).isEqualTo(
            CryptoDistributionResponse(
                balances = CryptoDistributionBalanceResponse(BigDecimal("66")),
                topCryptosLimit = 10,
                cryptos = (11 downTo 2).map { number ->
                    CryptoDistributionCryptoResponse(
                        coingeckoId = "crypto-$number",
                        name = "Crypto $number",
                        symbol = "T$number",
                        image = null,
                        balances = CryptoDistributionBalanceResponse(BigDecimal(number)),
                        allocationPercentage = BigDecimal(number)
                            .multiply(BigDecimal("100"))
                            .divide(BigDecimal("66"), 2, java.math.RoundingMode.HALF_UP)
                            .toDouble(),
                    )
                },
                others = CryptoDistributionOthersResponse(
                    name = "Others",
                    balances = CryptoDistributionBalanceResponse(BigDecimal("1")),
                    allocationPercentage = 1.52,
                    cryptoCount = 1,
                ),
            ),
        )
        assertThat(result.cryptos).hasSize(10)
        verify(exactly = 1) { cryptoService.retrieveAllByIds(ids.toSet()) }
    }

    @Test
    fun `should return all cryptos and no others when there are ten or fewer`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("bitcoin", 1, "2", platform),
            holding("ethereum", 1027, "1", platform),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("bitcoin", "ethereum"))
        } returns listOf(
            crypto("bitcoin", "BTC", BigDecimal("1")).copy(name = "Bitcoin"),
            crypto("ethereum", "ETH", BigDecimal("1")).copy(name = "Ethereum"),
        )

        val result = cryptoInsightsService.retrieveCryptoDistribution()

        assertThat(result).isEqualTo(
            CryptoDistributionResponse(
                balances = CryptoDistributionBalanceResponse(BigDecimal("3")),
                topCryptosLimit = 10,
                cryptos = listOf(
                    CryptoDistributionCryptoResponse(
                        coingeckoId = "bitcoin",
                        name = "Bitcoin",
                        symbol = "BTC",
                        image = null,
                        balances = CryptoDistributionBalanceResponse(BigDecimal("2")),
                        allocationPercentage = 66.67,
                    ),
                    CryptoDistributionCryptoResponse(
                        coingeckoId = "ethereum",
                        name = "Ethereum",
                        symbol = "ETH",
                        image = null,
                        balances = CryptoDistributionBalanceResponse(BigDecimal("1")),
                        allocationPercentage = 33.33,
                    ),
                ),
                others = null,
            ),
        )
    }

    @Test
    fun `should return exactly ten cryptos without an others aggregate at the cutoff`() {
        val ids = (1..10).map { "crypto-$it" }

        every {
            cryptoHoldingRepository.findAll()
        } returns ids.mapIndexed { index, id ->
            holding(id, index.toLong() + 1, (index + 1).toString(), platform)
        }
        every {
            cryptoService.retrieveAllByIds(ids.toSet())
        } returns ids.mapIndexed { index, id ->
            val number = index + 1
            crypto(id, "T$number", BigDecimal("1"))
        }

        val result = cryptoInsightsService.retrieveCryptoDistribution()

        assertThat(result.topCryptosLimit).isEqualTo(10)
        assertThat(result.balances.usd).isEqualByComparingTo(BigDecimal("55"))
        assertThat(result.cryptos).hasSize(10)
        assertThat(result.cryptos.first().coingeckoId).isEqualTo("crypto-10")
        assertThat(result.cryptos.last().coingeckoId).isEqualTo("crypto-1")
        assertThat(result.others).isNull()
    }

    @Test
    fun `should use name and CoinGecko ID as deterministic distribution tie breakers`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("zeta-id", 1, "1", platform),
            holding("alpha-id", 2, "1", platform),
            holding("beta-id", 3, "1", platform),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("zeta-id", "alpha-id", "beta-id"))
        } returns listOf(
            crypto("zeta-id", "ZED", BigDecimal("10")).copy(name = "Same"),
            crypto("alpha-id", "ALP", BigDecimal("10")).copy(name = "Same"),
            crypto("beta-id", "BET", BigDecimal("10")).copy(name = "Alpha"),
        )

        val result = cryptoInsightsService.retrieveCryptoDistribution()

        assertThat(result.cryptos.map { it.coingeckoId }).containsExactly(
            "beta-id",
            "alpha-id",
            "zeta-id",
        )
    }

    @Test
    fun `should return a zero balance and no cryptos when distribution has no positive holdings`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        assertThat(cryptoInsightsService.retrieveCryptoDistribution()).isEqualTo(
            CryptoDistributionResponse(
                balances = CryptoDistributionBalanceResponse(BigDecimal.ZERO),
                topCryptosLimit = 10,
                cryptos = emptyList(),
                others = null,
            ),
        )
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return partial distribution when crypto metadata is missing`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(holding("missing", 1, "1", platform))
        every { cryptoService.retrieveAllByIds(setOf("missing")) } returns emptyList()

        val result = cryptoInsightsService.retrieveCryptoDistribution()

        assertThat(result.balances.usd).isNull()
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.cryptos).isEmpty()
        assertThat(result.others).isNull()
    }

    @Test
    fun `should return partial distribution when a USD price is not positive`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(holding("bitcoin", 1, "1", platform))
        every {
            cryptoService.retrieveAllByIds(setOf("bitcoin"))
        } returns listOf(crypto("bitcoin", "BTC", BigDecimal("0")))

        val result = cryptoInsightsService.retrieveCryptoDistribution()

        assertThat(result.balances.usd).isNull()
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.cryptos).isEmpty()
        assertThat(result.others).isNull()
    }

    @Test
    fun `should return the top ten platforms and aggregate the remaining platforms`() {
        val platforms = (1..11).map { index ->
            PlatformEntity(UUID.randomUUID(), "PLATFORM-$index", "CEX")
        }

        every {
            cryptoHoldingRepository.findAllWithPlatform()
        } returns platforms.mapIndexed { index, platform ->
            holding("ethereum", 1027, (index + 1).toString(), platform)
        }
        every {
            cryptoService.retrieveAllByIds(setOf("ethereum"))
        } returns listOf(crypto("ethereum", "ETH", BigDecimal("1")))

        val result = cryptoInsightsService.retrievePlatformsDistribution()

        assertThat(result).isEqualTo(
            PlatformDistributionResponse(
                balances = PlatformDistributionBalanceResponse(BigDecimal("66")),
                topPlatformsLimit = 10,
                platforms = (11 downTo 2).map { number ->
                    val matchingPlatform = platforms[number - 1]
                    PlatformDistributionPlatformResponse(
                        id = checkNotNull(matchingPlatform.id),
                        name = matchingPlatform.name,
                        type = matchingPlatform.type,
                        balances = PlatformDistributionBalanceResponse(BigDecimal(number)),
                        allocationPercentage = BigDecimal(number)
                            .multiply(BigDecimal("100"))
                            .divide(BigDecimal("66"), 2, java.math.RoundingMode.HALF_UP)
                            .toDouble(),
                    )
                },
                others = PlatformDistributionOthersResponse(
                    name = "Others",
                    balances = PlatformDistributionBalanceResponse(BigDecimal("1")),
                    allocationPercentage = 1.52,
                    platformCount = 1,
                ),
            ),
        )
        verify(exactly = 1) { cryptoService.retrieveAllByIds(setOf("ethereum")) }
    }

    @Test
    fun `should return an empty platform distribution without fetching crypto metadata`() {
        every {
            cryptoHoldingRepository.findAllWithPlatform()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        assertThat(cryptoInsightsService.retrievePlatformsDistribution()).isEqualTo(
            PlatformDistributionResponse(
                balances = PlatformDistributionBalanceResponse(BigDecimal.ZERO),
                topPlatformsLimit = 10,
                platforms = emptyList(),
                others = null,
            ),
        )
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return partial platform distribution when crypto metadata is missing`() {
        every {
            cryptoHoldingRepository.findAllWithPlatform()
        } returns listOf(holding("missing", 1, "1", platform))
        every { cryptoService.retrieveAllByIds(setOf("missing")) } returns emptyList()

        val result = cryptoInsightsService.retrievePlatformsDistribution()

        assertThat(result.balances.usd).isNull()
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.platforms).isEmpty()
        assertThat(result.others).isNull()
    }

    @Test
    fun `should return every platform including platforms with no positive balance`() {
        val emptyPlatform = PlatformEntity(UUID.randomUUID(), "KRAKEN", "CEX")

        every { platformService.getAllPlatforms() } returns listOf(platform, emptyPlatform)
        every {
            cryptoHoldingRepository.findAllWithPlatform()
        } returns listOf(holding("tether", 825, "100", platform))
        every {
            cryptoService.retrieveAllByIds(setOf("tether"))
        } returns listOf(crypto("tether", "USDT", BigDecimal("1")))

        val result = cryptoInsightsService.retrievePlatformsBalanceInsights()

        assertThat(result.platforms).containsExactly(
            PlatformBalanceInsightResponse(
                id = checkNotNull(platform.id),
                name = "BINANCE",
                type = "CEX",
                balances = PlatformInsightsBalanceResponse(BigDecimal("100")),
                allocationPercentage = 100.0,
            ),
            PlatformBalanceInsightResponse(
                id = checkNotNull(emptyPlatform.id),
                name = "KRAKEN",
                type = "CEX",
                balances = PlatformInsightsBalanceResponse(BigDecimal.ZERO),
                allocationPercentage = 0.0,
            ),
        )
    }

    @Test
    fun `should order platform balance rows by balance then name`() {
        val zuluPlatform = PlatformEntity(UUID.randomUUID(), "ZULU", "CEX")
        val alphaPlatform = PlatformEntity(UUID.randomUUID(), "ALPHA", "DEX")

        every { platformService.getAllPlatforms() } returns listOf(zuluPlatform, alphaPlatform)
        every {
            cryptoHoldingRepository.findAllWithPlatform()
        } returns listOf(
            holding("tether", 825, "100", zuluPlatform),
            holding("tether", 825, "100", alphaPlatform),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("tether"))
        } returns listOf(crypto("tether", "USDT", BigDecimal("1")))

        val result = cryptoInsightsService.retrievePlatformsBalanceInsights()

        assertThat(result.platforms.map { it.name }).containsExactly("ALPHA", "ZULU")
    }

    @Test
    fun `should return zero allocations when all platforms have no positive balance`() {
        val secondPlatform = PlatformEntity(UUID.randomUUID(), "KRAKEN", "CEX")

        every { platformService.getAllPlatforms() } returns listOf(secondPlatform, platform)
        every {
            cryptoHoldingRepository.findAllWithPlatform()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", secondPlatform),
        )

        assertThat(cryptoInsightsService.retrievePlatformsBalanceInsights().platforms).containsExactly(
            PlatformBalanceInsightResponse(
                id = checkNotNull(platform.id),
                name = "BINANCE",
                type = "CEX",
                balances = PlatformInsightsBalanceResponse(BigDecimal.ZERO),
                allocationPercentage = 0.0,
            ),
            PlatformBalanceInsightResponse(
                id = checkNotNull(secondPlatform.id),
                name = "KRAKEN",
                type = "CEX",
                balances = PlatformInsightsBalanceResponse(BigDecimal.ZERO),
                allocationPercentage = 0.0,
            ),
        )
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return an empty platform table without querying holdings when no platforms exist`() {
        every { platformService.getAllPlatforms() } returns emptyList()

        assertThat(cryptoInsightsService.retrievePlatformsBalanceInsights().platforms).isEmpty()
        verify(exactly = 0) { cryptoHoldingRepository.findAllWithPlatform() }
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return partial platform table when crypto metadata is missing`() {
        every { platformService.getAllPlatforms() } returns listOf(platform)
        every {
            cryptoHoldingRepository.findAllWithPlatform()
        } returns listOf(holding("missing", 1, "1", platform))
        every { cryptoService.retrieveAllByIds(setOf("missing")) } returns emptyList()

        val result = cryptoInsightsService.retrievePlatformsBalanceInsights()

        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.platforms).containsExactly(
            PlatformBalanceInsightResponse(
                id = checkNotNull(platform.id),
                name = platform.name,
                type = platform.type,
                balances = PlatformInsightsBalanceResponse(null),
                allocationPercentage = null,
            ),
        )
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
            crypto("bitcoin", "BTC", BigDecimal("40000.125"), change24h = -1.75),
            crypto("ethereum", "ETH", BigDecimal("3000.50"), change24h = 3.25),
        )

        val result = cryptoInsightsService.retrieveCryptoChanges()

        assertThat(result).isEqualTo(
            CryptoChangesResponse(
                cryptos = listOf(
                    CryptoChangeResponse("ethereum", "ETH", BigDecimal("3000.50"), 3.25, null),
                    CryptoChangeResponse("bitcoin", "BTC", BigDecimal("40000.125"), -1.75, null),
                ),
            ),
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
            crypto("zeta", "ZED", BigDecimal("10.00"), change24h = 1.5),
            crypto("alpha", "ADA", BigDecimal("0.50"), change24h = 1.5),
        )

        assertThat(cryptoInsightsService.retrieveCryptoChanges().cryptos).containsExactly(
            CryptoChangeResponse("alpha", "ADA", BigDecimal("0.50"), 1.5, null),
            CryptoChangeResponse("zeta", "ZED", BigDecimal("10.00"), 1.5, null),
        )
    }

    @Test
    fun `should include unavailable cryptos and mark partial changes valuation`() {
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
            crypto("bitcoin", "BTC", BigDecimal("0"), change24h = 1.0),
            crypto("ethereum", "ETH", BigDecimal("0"), change24h = 2.0),
        )

        val result = cryptoInsightsService.retrieveCryptoChanges()

        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 3))
        assertThat(result.cryptos).containsExactly(
            CryptoChangeResponse(
                coingeckoId = "ethereum",
                symbol = "ETH",
                price = null,
                percentageChange = 2.0,
                valuationStatus = CryptoValuationStatus.UNAVAILABLE,
            ),
            CryptoChangeResponse(
                coingeckoId = "bitcoin",
                symbol = "BTC",
                price = null,
                percentageChange = 1.0,
                valuationStatus = CryptoValuationStatus.UNAVAILABLE,
            ),
            CryptoChangeResponse(
                coingeckoId = "missing",
                symbol = null,
                price = null,
                percentageChange = null,
                valuationStatus = CryptoValuationStatus.UNAVAILABLE,
            ),
        )
    }

    @Test
    fun `should return no changes without fetching metadata when there are no positive holdings`() {
        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        assertThat(cryptoInsightsService.retrieveCryptoChanges()).isEqualTo(
            CryptoChangesResponse(cryptos = emptyList()),
        )
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return total and per-platform crypto insights`() {
        val secondPlatform = PlatformEntity(
            UUID.fromString("223e4567-e89b-12d3-a456-426614174000"),
            "COLD WALLET",
            "COLD_WALLET",
        )
        val crypto = crypto("ethereum", "ETH", BigDecimal("3500.125"), btc = BigDecimal("0.08750313"))
            .copy(name = "Ethereum", image = "https://example.com/ethereum.png")

        every {
            cryptoHoldingRepository.findAllByCoinGeckoId("ethereum")
        } returns listOf(
            holding("ethereum", 1027, "1.75", platform),
            holding("ethereum", 1027, "0.75", secondPlatform),
        )
        every { cryptoService.retrieveAllByIds(setOf("ethereum")) } returns listOf(crypto)

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result).isEqualTo(
            CryptoInsightsResponse(
                cryptoInfo = CryptoInsightsInfoResponse(
                    coingeckoId = "ethereum",
                    name = "Ethereum",
                    symbol = "ETH",
                    image = "https://example.com/ethereum.png",
                    price = CryptoInsightsPriceResponse(BigDecimal("3500.125"), BigDecimal("0.08750313")),
                ),
                quantity = BigDecimal("2.50"),
                balances = CryptoInsightsBalanceResponse(BigDecimal("8750.31250")),
                topPlatformsLimit = 10,
                platforms = listOf(
                    CryptoPlatformInsightResponse(
                        platformId = checkNotNull(platform.id),
                        platformName = "BINANCE",
                        quantity = BigDecimal("1.75"),
                        balances = CryptoInsightsBalanceResponse(BigDecimal("6125.21875")),
                        allocationPercentage = 70.0,
                    ),
                    CryptoPlatformInsightResponse(
                        platformId = checkNotNull(secondPlatform.id),
                        platformName = "COLD WALLET",
                        quantity = BigDecimal("0.75"),
                        balances = CryptoInsightsBalanceResponse(BigDecimal("2625.09375")),
                        allocationPercentage = 30.0,
                    ),
                ),
                others = null,
            ),
        )
        verify(exactly = 1) { cryptoHoldingRepository.findAllByCoinGeckoId("ethereum") }
        verify(exactly = 1) { cryptoService.retrieveAllByIds(setOf("ethereum")) }
    }

    @Test
    fun `should pass through BTC unit price without calculating BTC balances`() {
        every {
            cryptoHoldingRepository.findAllByCoinGeckoId("ethereum")
        } returns listOf(holding("ethereum", 1027, "1", platform))
        every {
            cryptoService.retrieveAllByIds(setOf("ethereum"))
        } returns listOf(crypto("ethereum", "ETH", BigDecimal("1500"), btc = BigDecimal("0.0375")))

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.cryptoInfo.price.usd).isEqualByComparingTo("1500")
        assertThat(result.cryptoInfo.price.btc).isEqualByComparingTo("0.0375")
        assertThat(result.balances.usd).isEqualByComparingTo("1500")
    }

    @Test
    fun `should preserve crypto quantities and full precision for calculated USD values`() {
        every {
            cryptoHoldingRepository.findAllByCoinGeckoId("ethereum")
        } returns listOf(holding("ethereum", 1027, "1.230000000000000000", platform))
        every {
            cryptoService.retrieveAllByIds(setOf("ethereum"))
        } returns listOf(crypto("ethereum", "ETH", BigDecimal("1.000000000000000000")))

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result).isEqualTo(
            CryptoInsightsResponse(
                cryptoInfo = CryptoInsightsInfoResponse(
                    coingeckoId = "ethereum",
                    name = "ETH",
                    symbol = "ETH",
                    image = null,
                    price = CryptoInsightsPriceResponse(BigDecimal("1.000000000000000000")),
                ),
                quantity = BigDecimal("1.230000000000000000"),
                balances = CryptoInsightsBalanceResponse(BigDecimal("1.230000000000000000000000000000000000")),
                topPlatformsLimit = 10,
                platforms = listOf(
                    CryptoPlatformInsightResponse(
                        platformId = checkNotNull(platform.id),
                        platformName = "BINANCE",
                        quantity = BigDecimal("1.230000000000000000"),
                        balances = CryptoInsightsBalanceResponse(BigDecimal("1.230000000000000000000000000000000000")),
                        allocationPercentage = 100.0,
                    ),
                ),
                others = null,
            ),
        )
        verify(exactly = 1) { cryptoHoldingRepository.findAllByCoinGeckoId("ethereum") }
        verify(exactly = 1) { cryptoService.retrieveAllByIds(setOf("ethereum")) }
    }

    @Test
    fun `should order crypto insight platforms by name when allocations are equal`() {
        val alphaPlatform = PlatformEntity(
            UUID.fromString("723e4567-e89b-12d3-a456-426614174000"),
            "ALPHA WALLET",
            "HOT_WALLET",
        )
        val zuluPlatform = PlatformEntity(
            UUID.fromString("823e4567-e89b-12d3-a456-426614174000"),
            "ZULU WALLET",
            "COLD_WALLET",
        )

        every {
            cryptoHoldingRepository.findAllByCoinGeckoId("ethereum")
        } returns listOf(
            holding("ethereum", 1027, "1", zuluPlatform),
            holding("ethereum", 1027, "1", alphaPlatform),
        )
        every { cryptoService.retrieveAllByIds(setOf("ethereum")) } returns listOf(crypto("ethereum", "ETH", BigDecimal("100")))

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.platforms.map { it.platformName }).containsExactly("ALPHA WALLET", "ZULU WALLET")
        assertThat(result.platforms.map { it.allocationPercentage }).containsExactly(50.0, 50.0)
    }

    @Test
    fun `should prioritize exact platform balance when rounded allocations tie`() {
        val alphaPlatform = PlatformEntity(UUID.randomUUID(), "ALPHA WALLET", "CEX")
        val zuluPlatform = PlatformEntity(UUID.randomUUID(), "ZULU WALLET", "CEX")

        every {
            cryptoHoldingRepository.findAllByCoinGeckoId("ethereum")
        } returns listOf(
            holding("ethereum", 1027, "100", alphaPlatform),
            holding("ethereum", 1027, "100.01", zuluPlatform),
        )
        every { cryptoService.retrieveAllByIds(setOf("ethereum")) } returns listOf(crypto("ethereum", "ETH", BigDecimal("1")))

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.platforms.map { it.platformName }).containsExactly("ZULU WALLET", "ALPHA WALLET")
        assertThat(result.platforms.map { it.allocationPercentage }).containsExactly(50.0, 50.0)
    }

    @Test
    fun `should return all crypto platforms and aggregate those beyond the top ten`() {
        val platforms = (1..11).map { index ->
            PlatformEntity(UUID.randomUUID(), "PLATFORM-$index", "CEX")
        }

        every {
            cryptoHoldingRepository.findAllByCoinGeckoId("ethereum")
        } returns platforms.mapIndexed { index, platform ->
            holding("ethereum", 1027, (index + 1).toString(), platform)
        }
        every { cryptoService.retrieveAllByIds(setOf("ethereum")) } returns listOf(crypto("ethereum", "ETH", BigDecimal("1")))

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.topPlatformsLimit).isEqualTo(10)
        assertThat(result.platforms).hasSize(11)
        assertThat(result.platforms.first().platformName).isEqualTo("PLATFORM-11")
        assertThat(result.platforms.last().platformName).isEqualTo("PLATFORM-1")
        assertThat(result.others).isEqualTo(
            CryptoPlatformsOthersInsightResponse(
                name = "Others",
                quantity = BigDecimal("1"),
                balances = CryptoInsightsBalanceResponse(BigDecimal("1")),
                allocationPercentage = 1.52,
                platformCount = 1,
            ),
        )
    }

    @Test
    fun `should return not found when crypto has no positive holdings`() {
        every {
            cryptoHoldingRepository.findAllByCoinGeckoId("ethereum")
        } returns listOf(
            holding("ethereum", 1027, "0", platform),
            holding("ethereum", 1027, "-1", platform),
        )

        val exception = assertThrows<ResponseStatusException> {
            cryptoInsightsService.retrieveCryptoInsights("ethereum")
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return partial crypto detail when USD price is not positive`() {
        every {
            cryptoHoldingRepository.findAllByCoinGeckoId("ethereum")
        } returns listOf(holding("ethereum", 1027, "1", platform))
        every { cryptoService.retrieveAllByIds(setOf("ethereum")) } returns listOf(crypto("ethereum", "ETH", BigDecimal("0")))

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.cryptoInfo.valuationStatus).isEqualTo(CryptoValuationStatus.UNAVAILABLE)
        assertThat(result.cryptoInfo.price.usd).isNull()
        assertThat(result.balances.usd).isNull()
        assertThat(result.platforms.single().quantity).isEqualTo("1")
        assertThat(result.platforms.single().balances.usd).isNull()
        assertThat(result.platforms.single().allocationPercentage).isNull()
    }

    @Test
    fun `should return partial crypto detail when metadata is missing`() {
        every {
            cryptoHoldingRepository.findAllByCoinGeckoId("ethereum")
        } returns listOf(holding("ethereum", 1027, "1", platform))
        every { cryptoService.retrieveAllByIds(setOf("ethereum")) } returns emptyList()

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.cryptoInfo.coingeckoId).isEqualTo("ethereum")
        assertThat(result.cryptoInfo.name).isNull()
        assertThat(result.cryptoInfo.symbol).isNull()
        assertThat(result.cryptoInfo.valuationStatus).isEqualTo(CryptoValuationStatus.UNAVAILABLE)
        assertThat(result.quantity).isEqualTo("1")
    }

    @Test
    fun `should return platform total and crypto insights ordered by balance then name`() {
        val bitcoinHoldingId = UUID.fromString("323e4567-e89b-12d3-a456-426614174000")
        val ethereumHoldingId = UUID.fromString("423e4567-e89b-12d3-a456-426614174000")
        val cardanoHoldingId = UUID.fromString("523e4567-e89b-12d3-a456-426614174000")
        val platformId = checkNotNull(platform.id)

        every { platformService.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepository.findAllByPlatform(platform) } returns listOf(
            holding("ethereum", 1027, "0.5", platform, ethereumHoldingId),
            holding("bitcoin", 1, "0.05", platform, bitcoinHoldingId),
            holding("cardano", 2010, "100", platform, cardanoHoldingId),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("ethereum", "bitcoin", "cardano"))
        } returns listOf(
            crypto("ethereum", "ETH", BigDecimal("2000")).copy(name = "Ethereum"),
            crypto("bitcoin", "BTC", BigDecimal("40000")).copy(name = "Bitcoin", image = "https://example.com/bitcoin.png"),
            crypto("cardano", "ADA", BigDecimal("10")).copy(name = "Cardano"),
        )

        val result = cryptoInsightsService.retrievePlatformInsights(platformId)

        assertThat(result).isEqualTo(
            PlatformInsightsResponse(
                platformInfo = PlatformInsightsInfoResponse(platformId, "BINANCE", "CEX"),
                balances = PlatformInsightsBalanceResponse(BigDecimal("4000.00")),
                topCryptosLimit = 10,
                cryptos = listOf(
                    PlatformCryptoInsightResponse(
                        holdingId = bitcoinHoldingId,
                        coingeckoId = "bitcoin",
                        name = "Bitcoin",
                        symbol = "BTC",
                        image = "https://example.com/bitcoin.png",
                        quantity = BigDecimal("0.05"),
                        balances = PlatformInsightsBalanceResponse(BigDecimal("2000.00")),
                        allocationPercentage = 50.0,
                    ),
                    PlatformCryptoInsightResponse(
                        holdingId = cardanoHoldingId,
                        coingeckoId = "cardano",
                        name = "Cardano",
                        symbol = "ADA",
                        image = null,
                        quantity = BigDecimal("100"),
                        balances = PlatformInsightsBalanceResponse(BigDecimal("1000")),
                        allocationPercentage = 25.0,
                    ),
                    PlatformCryptoInsightResponse(
                        holdingId = ethereumHoldingId,
                        coingeckoId = "ethereum",
                        name = "Ethereum",
                        symbol = "ETH",
                        image = null,
                        quantity = BigDecimal("0.5"),
                        balances = PlatformInsightsBalanceResponse(BigDecimal("1000.0")),
                        allocationPercentage = 25.0,
                    ),
                ),
                others = null,
            ),
        )
        verify(exactly = 1) { platformService.getPlatformEntityByIdOrThrow(platformId) }
        verify(exactly = 1) { cryptoHoldingRepository.findAllByPlatform(platform) }
        verify(exactly = 1) { cryptoService.retrieveAllByIds(setOf("ethereum", "bitcoin", "cardano")) }
    }

    @Test
    fun `should keep unpriced platform holdings and return partial valuation`() {
        val platformId = checkNotNull(platform.id)
        val bitcoinHoldingId = UUID.randomUUID()
        val missingHoldingId = UUID.randomUUID()
        val invalidHoldingId = UUID.randomUUID()

        every { platformService.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepository.findAllByPlatform(platform) } returns listOf(
            holding("bitcoin", 1, "0.1", platform, bitcoinHoldingId),
            holding("missing", 2, "5", platform, missingHoldingId),
            holding("invalid", 3, "2", platform, invalidHoldingId),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("bitcoin", "missing", "invalid"))
        } returns listOf(
            crypto("bitcoin", "BTC", BigDecimal("1000")).copy(name = "Bitcoin"),
            crypto("invalid", "BAD", BigDecimal("0")).copy(name = "Invalid Coin"),
        )

        val result = cryptoInsightsService.retrievePlatformInsights(platformId)

        assertThat(result.balances.usd).isEqualByComparingTo(BigDecimal("100"))
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 2))
        assertThat(result.cryptos.map { it.coingeckoId }).containsExactly("bitcoin", "missing", "invalid")
        assertThat(result.cryptos.first().allocationPercentage).isEqualTo(100.0)
        assertThat(result.cryptos[1].quantity).isEqualByComparingTo(BigDecimal("5"))
        assertThat(result.cryptos[1].name).isNull()
        assertThat(result.cryptos[1].balances.usd).isNull()
        assertThat(result.cryptos[1].valuationStatus).isEqualTo(CryptoValuationStatus.UNAVAILABLE)
        assertThat(result.cryptos[2].name).isEqualTo("Invalid Coin")
        assertThat(result.cryptos[2].balances.usd).isNull()
        assertThat(result.cryptos[2].allocationPercentage).isNull()
        assertThat(result.cryptos[2].valuationStatus).isEqualTo(CryptoValuationStatus.UNAVAILABLE)
    }

    @Test
    fun `should prioritize exact crypto balance when rounded allocations tie`() {
        val platformId = checkNotNull(platform.id)
        val zuluHoldingId = UUID.randomUUID()
        val alphaHoldingId = UUID.randomUUID()

        every { platformService.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepository.findAllByPlatform(platform) } returns listOf(
            holding("alpha-crypto", 1, "1", platform, alphaHoldingId),
            holding("zulu-crypto", 2, "1", platform, zuluHoldingId),
        )
        every {
            cryptoService.retrieveAllByIds(setOf("alpha-crypto", "zulu-crypto"))
        } returns listOf(
            crypto("alpha-crypto", "ALP", BigDecimal("100")).copy(name = "Alpha"),
            crypto("zulu-crypto", "ZUL", BigDecimal("100.01")).copy(name = "Zulu"),
        )

        val result = cryptoInsightsService.retrievePlatformInsights(platformId)

        assertThat(result.cryptos.map { it.coingeckoId }).containsExactly("zulu-crypto", "alpha-crypto")
        assertThat(result.cryptos.map { it.allocationPercentage }).containsExactly(50.0, 50.0)
    }

    @Test
    fun `should return all platform cryptos and aggregate those beyond the top ten`() {
        val platformId = checkNotNull(platform.id)
        val holdings = (1..11).map { number ->
            holding(
                coinGeckoId = "crypto-$number",
                coinMarketCapId = number.toLong(),
                quantity = number.toString(),
                platform = platform,
            )
        }

        every { platformService.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepository.findAllByPlatform(platform) } returns holdings
        every {
            cryptoService.retrieveAllByIds((1..11).map { "crypto-$it" }.toSet())
        } returns (1..11).map { number ->
            crypto("crypto-$number", "T$number", BigDecimal("1")).copy(name = "Crypto $number")
        }

        val result = cryptoInsightsService.retrievePlatformInsights(platformId)

        assertThat(result.topCryptosLimit).isEqualTo(10)
        assertThat(result.cryptos).hasSize(11)
        assertThat(result.cryptos.first().coingeckoId).isEqualTo("crypto-11")
        assertThat(result.cryptos.last().coingeckoId).isEqualTo("crypto-1")
        assertThat(result.others).isEqualTo(
            PlatformCryptosOthersInsightResponse(
                name = "Others",
                balances = PlatformInsightsBalanceResponse(BigDecimal("1")),
                allocationPercentage = 1.52,
                cryptoCount = 1,
            ),
        )
    }

    @Test
    fun `should return a zero balance and no cryptos when platform has no positive holdings`() {
        val platformId = checkNotNull(platform.id)

        every { platformService.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepository.findAllByPlatform(platform) } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        val result = cryptoInsightsService.retrievePlatformInsights(platformId)

        assertThat(result).isEqualTo(
            PlatformInsightsResponse(
                platformInfo = PlatformInsightsInfoResponse(platformId, "BINANCE", "CEX"),
                balances = PlatformInsightsBalanceResponse(BigDecimal.ZERO),
                topCryptosLimit = 10,
                cryptos = emptyList(),
                others = null,
            ),
        )
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
    }

    @Test
    fun `should propagate not found when platform does not exist`() {
        val platformId = UUID.fromString("623e4567-e89b-12d3-a456-426614174000")

        every {
            platformService.getPlatformEntityByIdOrThrow(platformId)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $platformId not found")

        val exception = assertThrows<ResponseStatusException> {
            cryptoInsightsService.retrievePlatformInsights(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoHoldingRepository.findAllByPlatform(any()) }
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
