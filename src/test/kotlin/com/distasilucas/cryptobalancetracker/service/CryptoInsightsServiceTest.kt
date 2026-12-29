package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.external.transaction.CryptoSnapshotRequest
import com.distasilucas.cryptobalancetracker.model.external.transaction.HistoricalAverageBuySellPriceResponse
import com.distasilucas.cryptobalancetracker.model.external.transaction.HistoricalCryptoSummaryResponse
import com.distasilucas.cryptobalancetracker.model.external.transaction.HistoricalPnlResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoPriceChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.AssetAllocationItemResponse
import com.distasilucas.cryptobalancetracker.model.response.AssetAllocationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionOthersResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHistoricalAverageBuySellPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHistoricalPnlResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHistoricalSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightUsdValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsDetailedBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformsOthersInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.service.external.TransactionServiceClient
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.math.BigDecimal
import java.util.UUID
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException

class CryptoInsightsServiceTest {

    private val cryptoHoldingRepositoryMock = mockk<CryptoHoldingRepository>()
    private val cryptoServiceMock = mockk<CryptoService>()
    private val transactionServiceClientMock = mockk<TransactionServiceClient>()
    private val cryptoInsightsSupport = CryptoInsightsSupport(cryptoServiceMock)
    private val platform = PlatformEntity(
        UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
        "BINANCE",
        "CEX",
    )
    private val cryptoInsightsService = CryptoInsightsService(
        cryptoHoldingRepositoryMock,
        cryptoServiceMock,
        cryptoInsightsSupport,
        transactionServiceClientMock,
    )

    @Test
    fun `should aggregate holdings across platforms and return cryptos in USD balance order`() {
        val secondPlatform = PlatformEntity(
            UUID.fromString("223e4567-e89b-12d3-a456-426614174000"),
            "KRAKEN",
            "CEX",
        )

        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1, "0.5", platform),
            holding("bitcoin", 1, "0.25", secondPlatform),
            holding("ethereum", 1027, "2", platform),
            holding("tether", 825, "1500", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum", "tether"))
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
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum", "tether")) }
    }

    @Test
    fun `should return at most ten cryptos`() {
        val ids = (1..11).map { "crypto-$it" }

        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns ids.mapIndexed { index, id ->
            holding(id, index.toLong(), (index + 1).toString(), platform)
        }
        every {
            cryptoServiceMock.retrieveAllByIds(ids.toSet())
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
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1, "1", platform),
            holding("ethereum", 1027, "1", platform),
            holding("missing", 2, "1", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum", "missing"))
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
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        assertThat(cryptoInsightsService.retrieveTopCryptos().cryptos).isEmpty()
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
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
            cryptoHoldingRepositoryMock.findAll()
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
            cryptoServiceMock.retrieveAllByIds(cryptoIds)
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
        every {
            transactionServiceClientMock.retrieveHistoricalSummary(any())
        } returns mapOf(
            "bitcoin" to HistoricalCryptoSummaryResponse(
                averageBuySellPrice = HistoricalAverageBuySellPriceResponse("95000", "100000"),
                historicalPnl = HistoricalPnlResponse("125.50", "5", "1000.000", "3.25"),
            ),
            "ethereum" to HistoricalCryptoSummaryResponse(
                averageBuySellPrice = HistoricalAverageBuySellPriceResponse("2500", "2800"),
                historicalPnl = HistoricalPnlResponse("600", "12", "400", "8"),
            ),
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
                        historicalSummary = CryptoHistoricalSummaryResponse(
                            averageBuySellPrice = CryptoHistoricalAverageBuySellPriceResponse(
                                BigDecimal("95000"),
                                BigDecimal("100000"),
                            ),
                            historicalPnl = CryptoHistoricalPnlResponse(
                                BigDecimal("125.50"),
                                BigDecimal("5"),
                                BigDecimal("1000.000"),
                                BigDecimal("3.25"),
                            ),
                        ),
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
                        historicalSummary = CryptoHistoricalSummaryResponse(
                            averageBuySellPrice = CryptoHistoricalAverageBuySellPriceResponse(
                                BigDecimal("2500"),
                                BigDecimal("2800"),
                            ),
                            historicalPnl = CryptoHistoricalPnlResponse(
                                BigDecimal("600"),
                                BigDecimal("12"),
                                BigDecimal("400"),
                                BigDecimal("8"),
                            ),
                        ),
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
                        historicalSummary = null,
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
        verify(exactly = 1) {
            transactionServiceClientMock.retrieveHistoricalSummary(
                mapOf(
                    "bitcoin" to CryptoSnapshotRequest(BigDecimal("100000"), BigDecimal("0.3")),
                    "ethereum" to CryptoSnapshotRequest(BigDecimal("3000"), BigDecimal("2")),
                    "tether" to CryptoSnapshotRequest(BigDecimal("1"), BigDecimal("1500")),
                ),
            )
        }
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(cryptoIds) }
    }

    @Test
    fun `should return complete zero balance when there are no positive crypto holdings`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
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
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return the top ten cryptos and aggregate the remaining cryptos`() {
        val ids = (1..11).map { "crypto-$it" }

        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns ids.mapIndexed { index, id ->
            holding(id, index.toLong() + 1, (index + 1).toString(), platform)
        }
        every {
            cryptoServiceMock.retrieveAllByIds(ids.toSet())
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
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(ids.toSet()) }
    }

    @Test
    fun `should return all cryptos and no others when there are ten or fewer`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1, "2", platform),
            holding("ethereum", 1027, "1", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum"))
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
            cryptoHoldingRepositoryMock.findAll()
        } returns ids.mapIndexed { index, id ->
            holding(id, index.toLong() + 1, (index + 1).toString(), platform)
        }
        every {
            cryptoServiceMock.retrieveAllByIds(ids.toSet())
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
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("zeta-id", 1, "1", platform),
            holding("alpha-id", 2, "1", platform),
            holding("beta-id", 3, "1", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("zeta-id", "alpha-id", "beta-id"))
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
            cryptoHoldingRepositoryMock.findAll()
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
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return partial distribution when crypto metadata is missing`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(holding("missing", 1, "1", platform))
        every { cryptoServiceMock.retrieveAllByIds(setOf("missing")) } returns emptyList()

        val result = cryptoInsightsService.retrieveCryptoDistribution()

        assertThat(result.balances.usd).isNull()
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.cryptos).isEmpty()
        assertThat(result.others).isNull()
    }

    @Test
    fun `should return partial distribution when a USD price is not positive`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(holding("bitcoin", 1, "1", platform))
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin"))
        } returns listOf(crypto("bitcoin", "BTC", BigDecimal("0")))

        val result = cryptoInsightsService.retrieveCryptoDistribution()

        assertThat(result.balances.usd).isNull()
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.cryptos).isEmpty()
        assertThat(result.others).isNull()
    }

    @Test
    fun `should aggregate holdings by bitcoin stablecoin and altcoin categories`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1, "0.125", platform),
            holding("bitcoin", 1, "0.075", platform),
            holding("tether", 825, "5000", platform),
            holding("ethereum", 1027, "1", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "tether", "ethereum"))
        } returns listOf(
            crypto("bitcoin", "BTC", BigDecimal("100000")),
            crypto("tether", "USDT", BigDecimal("1"), btc = BigDecimal("0.00001"), stablecoin = true),
            crypto("ethereum", "ETH", BigDecimal("5000"), btc = BigDecimal("0.05")),
        )

        val result = cryptoInsightsService.retrieveAssetAllocation()

        assertThat(result).isEqualTo(
            AssetAllocationResponse(
                assets = listOf(
                    AssetAllocationItemResponse("bitcoin", BigDecimal("20000.000"), BigDecimal("0.200"), 66.67),
                    AssetAllocationItemResponse("stablecoins", BigDecimal("5000"), BigDecimal("0.05000000"), 16.67),
                    AssetAllocationItemResponse("altcoins", BigDecimal("5000"), BigDecimal("0.05000000"), 16.67),
                ),
            ),
        )
        verify(exactly = 1) {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "tether", "ethereum"))
        }
    }

    @Test
    fun `should return zero balances for empty categories and empty portfolio`() {
        every { cryptoHoldingRepositoryMock.findAll() } returns emptyList()

        val result = cryptoInsightsService.retrieveAssetAllocation()

        assertThat(result).isEqualTo(
            AssetAllocationResponse(
                assets = listOf(
                    AssetAllocationItemResponse("bitcoin", BigDecimal.ZERO, BigDecimal.ZERO, 0.0),
                    AssetAllocationItemResponse("stablecoins", BigDecimal.ZERO, BigDecimal.ZERO, 0.0),
                    AssetAllocationItemResponse("altcoins", BigDecimal.ZERO, BigDecimal.ZERO, 0.0),
                ),
            ),
        )
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should omit assets with missing metadata and mark incomplete valuation`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("ethereum", 1027, "1", platform),
            holding("unknown-crypto", 999, "2", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("ethereum", "unknown-crypto"))
        } returns listOf(crypto("ethereum", "ETH", BigDecimal("2500")))

        val result = cryptoInsightsService.retrieveAssetAllocation()

        assertThat(result.assets).containsExactly(
            AssetAllocationItemResponse("bitcoin", BigDecimal.ZERO, BigDecimal.ZERO, 0.0),
            AssetAllocationItemResponse("stablecoins", BigDecimal.ZERO, BigDecimal.ZERO, 0.0),
            AssetAllocationItemResponse("altcoins", BigDecimal("2500"), null, 100.0),
        )
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 2))
    }

    @Test
    fun `should return null for category values with no valid prices and count each affected crypto once`() {
        every { cryptoHoldingRepositoryMock.findAll() } returns listOf(holding("ethereum", 1027, "1", platform))
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("ethereum"))
        } returns listOf(crypto("ethereum", "ETH", BigDecimal("0")))

        val result = cryptoInsightsService.retrieveAssetAllocation()

        assertThat(result.assets).containsExactly(
            AssetAllocationItemResponse("bitcoin", BigDecimal.ZERO, BigDecimal.ZERO, 0.0),
            AssetAllocationItemResponse("stablecoins", BigDecimal.ZERO, BigDecimal.ZERO, 0.0),
            AssetAllocationItemResponse("altcoins", null, null, null),
        )
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
    }

    @Test
    fun `should return current prices and 24-hour changes ordered by percentage descending`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("ethereum", 1027, "2", platform),
            holding("bitcoin", 1, "0.5", platform),
            holding("bitcoin", 1, "0.25", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum"))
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
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum")) }
    }

    @Test
    fun `should order crypto changes by ticker when percentage changes are equal`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("zeta", 3, "1", platform),
            holding("alpha", 4, "1", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("zeta", "alpha"))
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
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1, "1", platform),
            holding("ethereum", 1027, "1", platform),
            holding("missing", 2, "1", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum", "missing"))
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
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        assertThat(cryptoInsightsService.retrieveCryptoChanges()).isEqualTo(
            CryptoChangesResponse(cryptos = emptyList()),
        )
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return total and per-platform crypto insights`() {
        val secondPlatform = PlatformEntity(
            UUID.fromString("223e4567-e89b-12d3-a456-426614174000"),
            "COLD WALLET",
            "COLD_WALLET",
        )
        val binanceHoldingId = UUID.fromString("323e4567-e89b-12d3-a456-426614174000")
        val coldWalletHoldingId = UUID.fromString("423e4567-e89b-12d3-a456-426614174000")
        val crypto = crypto("ethereum", "ETH", BigDecimal("3500.125"), btc = BigDecimal("0.08750313"))
            .copy(name = "Ethereum", image = "https://example.com/ethereum.png")

        every {
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum")
        } returns listOf(
            holding("ethereum", 1027, "1.75", platform, binanceHoldingId),
            holding("ethereum", 1027, "0.75", secondPlatform, coldWalletHoldingId),
        )
        every { cryptoServiceMock.retrieveAllByIds(setOf("ethereum")) } returns listOf(crypto)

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
                balances = CryptoInsightsDetailedBalanceResponse(
                    usd = BigDecimal("8750.31250"),
                    btc = BigDecimal("0.21875783"),
                ),
                topPlatformsLimit = 10,
                platforms = listOf(
                    CryptoPlatformInsightResponse(
                        platformId = checkNotNull(platform.id),
                        holdingId = binanceHoldingId,
                        platformName = "BINANCE",
                        quantity = BigDecimal("1.75"),
                        balances = CryptoInsightsDetailedBalanceResponse(
                            usd = BigDecimal("6125.21875"),
                            btc = BigDecimal("0.15313048"),
                        ),
                        allocationPercentage = 70.0,
                    ),
                    CryptoPlatformInsightResponse(
                        platformId = checkNotNull(secondPlatform.id),
                        holdingId = coldWalletHoldingId,
                        platformName = "COLD WALLET",
                        quantity = BigDecimal("0.75"),
                        balances = CryptoInsightsDetailedBalanceResponse(
                            usd = BigDecimal("2625.09375"),
                            btc = BigDecimal("0.06562735"),
                        ),
                        allocationPercentage = 30.0,
                    ),
                ),
                others = null,
            ),
        )
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum") }
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("ethereum")) }
    }

    @Test
    fun `should calculate crypto BTC balances from the BTC unit price`() {
        every {
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum")
        } returns listOf(holding("ethereum", 1027, "1", platform))
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("ethereum"))
        } returns listOf(crypto("ethereum", "ETH", BigDecimal("1500"), btc = BigDecimal("0.0375")))

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.cryptoInfo.price.usd).isEqualByComparingTo("1500")
        assertThat(result.cryptoInfo.price.btc).isEqualByComparingTo("0.0375")
        assertThat(result.balances.usd).isEqualByComparingTo("1500")
        assertThat(result.balances.btc).isEqualByComparingTo("0.0375")
        assertThat(result.platforms.single().balances.btc).isEqualByComparingTo("0.0375")
    }

    @Test
    fun `should preserve crypto quantities and full precision for calculated USD values`() {
        val holdingId = UUID.fromString("523e4567-e89b-12d3-a456-426614174000")

        every {
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum")
        } returns listOf(holding("ethereum", 1027, "1.230000000000000000", platform, holdingId))
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("ethereum"))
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
                balances = CryptoInsightsDetailedBalanceResponse(
                    usd = BigDecimal("1.230000000000000000000000000000000000"),
                ),
                topPlatformsLimit = 10,
                platforms = listOf(
                    CryptoPlatformInsightResponse(
                        platformId = checkNotNull(platform.id),
                        holdingId = holdingId,
                        platformName = "BINANCE",
                        quantity = BigDecimal("1.230000000000000000"),
                        balances = CryptoInsightsDetailedBalanceResponse(
                            usd = BigDecimal("1.230000000000000000000000000000000000"),
                        ),
                        allocationPercentage = 100.0,
                    ),
                ),
                others = null,
            ),
        )
        assertThat(result.balances.btc).isNull()
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum") }
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("ethereum")) }
    }

    @Test
    fun `should reject multiple holdings for one crypto and platform`() {
        every {
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum")
        } returns listOf(
            holding("ethereum", 1027, "1", platform),
            holding("ethereum", 1027, "2", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("ethereum"))
        } returns listOf(crypto("ethereum", "ETH", BigDecimal("1500")))

        val exception = assertThrows<IllegalStateException> {
            cryptoInsightsService.retrieveCryptoInsights("ethereum")
        }

        assertThat(exception)
            .hasMessageContaining("Expected exactly one holding for coingeckoId=ethereum")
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
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum")
        } returns listOf(
            holding("ethereum", 1027, "1", zuluPlatform),
            holding("ethereum", 1027, "1", alphaPlatform),
        )
        every { cryptoServiceMock.retrieveAllByIds(setOf("ethereum")) } returns listOf(crypto("ethereum", "ETH", BigDecimal("100")))

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.platforms.map { it.platformName }).containsExactly("ALPHA WALLET", "ZULU WALLET")
        assertThat(result.platforms.map { it.allocationPercentage }).containsExactly(50.0, 50.0)
    }

    @Test
    fun `should prioritize exact platform balance when rounded allocations tie`() {
        val alphaPlatform = PlatformEntity(UUID.randomUUID(), "ALPHA WALLET", "CEX")
        val zuluPlatform = PlatformEntity(UUID.randomUUID(), "ZULU WALLET", "CEX")

        every {
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum")
        } returns listOf(
            holding("ethereum", 1027, "100", alphaPlatform),
            holding("ethereum", 1027, "100.01", zuluPlatform),
        )
        every { cryptoServiceMock.retrieveAllByIds(setOf("ethereum")) } returns listOf(crypto("ethereum", "ETH", BigDecimal("1")))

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
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum")
        } returns platforms.mapIndexed { index, platform ->
            holding("ethereum", 1027, (index + 1).toString(), platform)
        }
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("ethereum"))
        } returns listOf(crypto("ethereum", "ETH", BigDecimal("1"), btc = BigDecimal("0.5")))

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.topPlatformsLimit).isEqualTo(10)
        assertThat(result.platforms).hasSize(11)
        assertThat(result.platforms.first().platformName).isEqualTo("PLATFORM-11")
        assertThat(result.platforms.last().platformName).isEqualTo("PLATFORM-1")
        assertThat(result.others).isEqualTo(
            CryptoPlatformsOthersInsightResponse(
                name = "Others",
                quantity = BigDecimal("1"),
                balances = CryptoInsightsDetailedBalanceResponse(
                    usd = BigDecimal("1"),
                    btc = BigDecimal("0.50000000"),
                ),
                allocationPercentage = 1.52,
                platformCount = 1,
            ),
        )
    }

    @Test
    fun `should return not found when crypto has no positive holdings`() {
        every {
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum")
        } returns listOf(
            holding("ethereum", 1027, "0", platform),
            holding("ethereum", 1027, "-1", platform),
        )

        val exception = assertThrows<ResponseStatusException> {
            cryptoInsightsService.retrieveCryptoInsights("ethereum")
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return partial crypto detail when USD price is not positive`() {
        every {
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum")
        } returns listOf(holding("ethereum", 1027, "1", platform))
        every { cryptoServiceMock.retrieveAllByIds(setOf("ethereum")) } returns listOf(crypto("ethereum", "ETH", BigDecimal("0")))

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.cryptoInfo.valuationStatus).isEqualTo(CryptoValuationStatus.UNAVAILABLE)
        assertThat(result.cryptoInfo.price.usd).isNull()
        assertThat(result.balances.usd).isNull()
        assertThat(result.platforms.single().quantity).isEqualTo("1")
        assertThat(result.platforms.single().balances.usd).isNull()
        assertThat(result.balances.btc).isNull()
        assertThat(result.platforms.single().balances.btc).isNull()
        assertThat(result.platforms.single().allocationPercentage).isNull()
    }

    @Test
    fun `should use quantity as the BTC balance for Bitcoin`() {
        every {
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("bitcoin")
        } returns listOf(holding("bitcoin", 1, "0.375", platform))
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin"))
        } returns listOf(crypto("bitcoin", "BTC", BigDecimal("65000")))

        val result = cryptoInsightsService.retrieveCryptoInsights("bitcoin")

        assertThat(result.cryptoInfo.price.btc).isEqualByComparingTo(BigDecimal.ONE)
        assertThat(result.balances.btc).isEqualByComparingTo("0.375")
        assertThat(result.platforms.single().balances.btc).isEqualByComparingTo("0.375")
    }

    @Test
    fun `should return partial crypto detail when metadata is missing`() {
        every {
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("ethereum")
        } returns listOf(holding("ethereum", 1027, "1", platform))
        every { cryptoServiceMock.retrieveAllByIds(setOf("ethereum")) } returns emptyList()

        val result = cryptoInsightsService.retrieveCryptoInsights("ethereum")

        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.cryptoInfo.coingeckoId).isEqualTo("ethereum")
        assertThat(result.cryptoInfo.name).isNull()
        assertThat(result.cryptoInfo.symbol).isNull()
        assertThat(result.cryptoInfo.valuationStatus).isEqualTo(CryptoValuationStatus.UNAVAILABLE)
        assertThat(result.quantity).isEqualTo("1")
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
        stablecoin: Boolean = false,
    ) = CryptoResponse(
        name = symbol,
        coingeckoId = coinGeckoId,
        symbol = symbol,
        image = null,
        price = Price(usd = price, btc = btc),
        priceChange = PriceChange(0.0, change24h, 0.0, 0.0),
        stablecoin = stablecoin,
    )
}
