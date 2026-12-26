package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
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
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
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

class PlatformInsightsServiceTest {

    private val cryptoHoldingRepositoryMock = mockk<CryptoHoldingRepository>()
    private val cryptoServiceMock = mockk<CryptoService>()
    private val cryptoInsightsSupport = CryptoInsightsSupport(cryptoServiceMock)
    private val platform = PlatformEntity(
        UUID.fromString("123e4567-e89b-12d3-a456-426614174000"),
        "BINANCE",
        "CEX",
    )
    private val platformServiceMock = mockk<PlatformService>()
    private val platformInsightsService = PlatformInsightsService(
        platformServiceMock,
        cryptoInsightsSupport,
        cryptoHoldingRepositoryMock,
    )

    @Test
    fun `should return the top ten platforms and aggregate the remaining platforms`() {
        val platforms = (1..11).map { index ->
            PlatformEntity(UUID.randomUUID(), "PLATFORM-$index", "CEX")
        }

        every {
            cryptoHoldingRepositoryMock.findAllWithPlatform()
        } returns platforms.mapIndexed { index, platform ->
            holding("ethereum", 1027, (index + 1).toString(), platform)
        }
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("ethereum"))
        } returns listOf(crypto("ethereum", "ETH", BigDecimal("1")))

        val result = platformInsightsService.retrievePlatformsDistribution()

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
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("ethereum")) }
    }

    @Test
    fun `should return an empty platform distribution without fetching crypto metadata`() {
        every {
            cryptoHoldingRepositoryMock.findAllWithPlatform()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        assertThat(platformInsightsService.retrievePlatformsDistribution()).isEqualTo(
            PlatformDistributionResponse(
                balances = PlatformDistributionBalanceResponse(BigDecimal.ZERO),
                topPlatformsLimit = 10,
                platforms = emptyList(),
                others = null,
            ),
        )
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return partial platform distribution when crypto metadata is missing`() {
        every {
            cryptoHoldingRepositoryMock.findAllWithPlatform()
        } returns listOf(holding("missing", 1, "1", platform))
        every { cryptoServiceMock.retrieveAllByIds(setOf("missing")) } returns emptyList()

        val result = platformInsightsService.retrievePlatformsDistribution()

        assertThat(result.balances.usd).isNull()
        assertThat(result.valuation).isEqualTo(CryptoInsightsValuationResponse(false, 1))
        assertThat(result.platforms).isEmpty()
        assertThat(result.others).isNull()
    }

    @Test
    fun `should return every platform including platforms with no positive balance`() {
        val emptyPlatform = PlatformEntity(UUID.randomUUID(), "KRAKEN", "CEX")

        every { platformServiceMock.getAllPlatforms() } returns listOf(platform, emptyPlatform)
        every {
            cryptoHoldingRepositoryMock.findAllWithPlatform()
        } returns listOf(holding("tether", 825, "100", platform))
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("tether"))
        } returns listOf(crypto("tether", "USDT", BigDecimal("1")))

        val result = platformInsightsService.retrievePlatformsBalanceInsights()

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

        every { platformServiceMock.getAllPlatforms() } returns listOf(zuluPlatform, alphaPlatform)
        every {
            cryptoHoldingRepositoryMock.findAllWithPlatform()
        } returns listOf(
            holding("tether", 825, "100", zuluPlatform),
            holding("tether", 825, "100", alphaPlatform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("tether"))
        } returns listOf(crypto("tether", "USDT", BigDecimal("1")))

        val result = platformInsightsService.retrievePlatformsBalanceInsights()

        assertThat(result.platforms.map { it.name }).containsExactly("ALPHA", "ZULU")
    }

    @Test
    fun `should order priced platforms by balance name and ID before unpriced platforms`() {
        val alphaId1 = UUID.fromString("00000000-0000-0000-0000-000000000001")
        val alphaId2 = UUID.fromString("00000000-0000-0000-0000-000000000002")
        val betaId = UUID.fromString("00000000-0000-0000-0000-000000000003")
        val gammaId = UUID.fromString("00000000-0000-0000-0000-000000000004")
        val unpricedId = UUID.fromString("00000000-0000-0000-0000-000000000005")
        val alphaId2Platform = PlatformEntity(alphaId2, "ALPHA", "CEX")
        val unpricedPlatform = PlatformEntity(unpricedId, "UNPRICED", "CEX")
        val betaPlatform = PlatformEntity(betaId, "BETA", "CEX")
        val gammaPlatform = PlatformEntity(gammaId, "GAMMA", "CEX")
        val alphaId1Platform = PlatformEntity(alphaId1, "ALPHA", "CEX")

        every {
            platformServiceMock.getAllPlatforms()
        } returns listOf(alphaId2Platform, unpricedPlatform, betaPlatform, gammaPlatform, alphaId1Platform)
        every {
            cryptoHoldingRepositoryMock.findAllWithPlatform()
        } returns listOf(
            holding("tether", 825, "100", alphaId2Platform),
            holding("missing", 1, "1", unpricedPlatform),
            holding("tether", 825, "100", betaPlatform),
            holding("tether", 825, "50", gammaPlatform),
            holding("tether", 825, "100", alphaId1Platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("tether", "missing"))
        } returns listOf(crypto("tether", "USDT", BigDecimal.ONE))

        val result = platformInsightsService.retrievePlatformsBalanceInsights()

        assertThat(result.platforms.map { it.id }).containsExactly(
            alphaId1,
            alphaId2,
            betaId,
            gammaId,
            unpricedId,
        )
        assertThat(result.platforms.map { it.allocationPercentage }).containsExactly(
            28.57,
            28.57,
            28.57,
            14.29,
            null,
        )
    }

    @Test
    fun `should return zero allocations when all platforms have no positive balance`() {
        val secondPlatform = PlatformEntity(UUID.randomUUID(), "KRAKEN", "CEX")

        every { platformServiceMock.getAllPlatforms() } returns listOf(secondPlatform, platform)
        every {
            cryptoHoldingRepositoryMock.findAllWithPlatform()
        } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", secondPlatform),
        )

        assertThat(platformInsightsService.retrievePlatformsBalanceInsights().platforms).containsExactly(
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
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return an empty platform table without querying holdings when no platforms exist`() {
        every { platformServiceMock.getAllPlatforms() } returns emptyList()

        assertThat(platformInsightsService.retrievePlatformsBalanceInsights().platforms).isEmpty()
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAllWithPlatform() }
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return partial platform table when crypto metadata is missing`() {
        every { platformServiceMock.getAllPlatforms() } returns listOf(platform)
        every {
            cryptoHoldingRepositoryMock.findAllWithPlatform()
        } returns listOf(holding("missing", 1, "1", platform))
        every { cryptoServiceMock.retrieveAllByIds(setOf("missing")) } returns emptyList()

        val result = platformInsightsService.retrievePlatformsBalanceInsights()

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
    fun `should return platform total and crypto insights ordered by balance then name`() {
        val bitcoinHoldingId = UUID.fromString("323e4567-e89b-12d3-a456-426614174000")
        val ethereumHoldingId = UUID.fromString("423e4567-e89b-12d3-a456-426614174000")
        val cardanoHoldingId = UUID.fromString("523e4567-e89b-12d3-a456-426614174000")
        val platformId = checkNotNull(platform.id)

        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepositoryMock.findAllByPlatform(platform) } returns listOf(
            holding("ethereum", 1027, "0.5", platform, ethereumHoldingId),
            holding("bitcoin", 1, "0.05", platform, bitcoinHoldingId),
            holding("cardano", 2010, "100", platform, cardanoHoldingId),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("ethereum", "bitcoin", "cardano"))
        } returns listOf(
            crypto("ethereum", "ETH", BigDecimal("2000"), btc = BigDecimal("0.05")).copy(name = "Ethereum"),
            crypto("bitcoin", "BTC", BigDecimal("40000"), btc = BigDecimal.ONE)
                .copy(name = "Bitcoin", image = "https://example.com/bitcoin.png"),
            crypto("cardano", "ADA", BigDecimal("10"), btc = BigDecimal("0.00025")).copy(name = "Cardano"),
        )

        val result = platformInsightsService.retrievePlatformInsights(platformId)

        assertThat(result).isEqualTo(
            PlatformInsightsResponse(
                platformInfo = PlatformInsightsInfoResponse(platformId, "BINANCE", "CEX"),
                balances = PlatformInsightsTotalBalanceResponse(
                    usd = BigDecimal("4000.00"),
                    btc = BigDecimal("0.10000000"),
                ),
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
        verify(exactly = 1) { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) }
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAllByPlatform(platform) }
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("ethereum", "bitcoin", "cardano")) }
    }

    @Test
    fun `should keep unpriced platform holdings and return partial valuation`() {
        val platformId = checkNotNull(platform.id)
        val bitcoinHoldingId = UUID.randomUUID()
        val missingHoldingId = UUID.randomUUID()
        val invalidHoldingId = UUID.randomUUID()

        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepositoryMock.findAllByPlatform(platform) } returns listOf(
            holding("bitcoin", 1, "0.1", platform, bitcoinHoldingId),
            holding("missing", 2, "5", platform, missingHoldingId),
            holding("invalid", 3, "2", platform, invalidHoldingId),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "missing", "invalid"))
        } returns listOf(
            crypto("bitcoin", "BTC", BigDecimal("1000"), btc = BigDecimal.ONE).copy(name = "Bitcoin"),
            crypto("invalid", "BAD", BigDecimal("0")).copy(name = "Invalid Coin"),
        )

        val result = platformInsightsService.retrievePlatformInsights(platformId)

        assertThat(result.balances.usd).isEqualByComparingTo(BigDecimal("100"))
        assertThat(result.balances.btc).isEqualByComparingTo(BigDecimal("0.10000000"))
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
    fun `should return null total BTC balance when no holding has a positive BTC price`() {
        val platformId = checkNotNull(platform.id)

        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepositoryMock.findAllByPlatform(platform) } returns listOf(
            holding("tether", 825, "100", platform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("tether"))
        } returns listOf(crypto("tether", "USDT", BigDecimal.ONE, btc = BigDecimal.ZERO))

        val result = platformInsightsService.retrievePlatformInsights(platformId)

        assertThat(result.balances.usd).isEqualByComparingTo(BigDecimal("100"))
        assertThat(result.balances.btc).isNull()
    }

    @Test
    fun `should prioritize exact crypto balance when rounded allocations tie`() {
        val platformId = checkNotNull(platform.id)
        val zuluHoldingId = UUID.randomUUID()
        val alphaHoldingId = UUID.randomUUID()

        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepositoryMock.findAllByPlatform(platform) } returns listOf(
            holding("alpha-crypto", 1, "1", platform, alphaHoldingId),
            holding("zulu-crypto", 2, "1", platform, zuluHoldingId),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("alpha-crypto", "zulu-crypto"))
        } returns listOf(
            crypto("alpha-crypto", "ALP", BigDecimal("100")).copy(name = "Alpha"),
            crypto("zulu-crypto", "ZUL", BigDecimal("100.01")).copy(name = "Zulu"),
        )

        val result = platformInsightsService.retrievePlatformInsights(platformId)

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

        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepositoryMock.findAllByPlatform(platform) } returns holdings
        every {
            cryptoServiceMock.retrieveAllByIds((1..11).map { "crypto-$it" }.toSet())
        } returns (1..11).map { number ->
            crypto("crypto-$number", "T$number", BigDecimal("1")).copy(name = "Crypto $number")
        }

        val result = platformInsightsService.retrievePlatformInsights(platformId)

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

        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepositoryMock.findAllByPlatform(platform) } returns listOf(
            holding("zero", 1, "0", platform),
            holding("negative", 2, "-1", platform),
        )

        val result = platformInsightsService.retrievePlatformInsights(platformId)

        assertThat(result).isEqualTo(
            PlatformInsightsResponse(
                platformInfo = PlatformInsightsInfoResponse(platformId, "BINANCE", "CEX"),
                balances = PlatformInsightsTotalBalanceResponse(
                    usd = BigDecimal.ZERO,
                    btc = BigDecimal.ZERO,
                ),
                topCryptosLimit = 10,
                cryptos = emptyList(),
                others = null,
            ),
        )
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should propagate not found when platform does not exist`() {
        val platformId = UUID.fromString("623e4567-e89b-12d3-a456-426614174000")

        every {
            platformServiceMock.getPlatformEntityByIdOrThrow(platformId)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $platformId not found")

        val exception = assertThrows<ResponseStatusException> {
            platformInsightsService.retrievePlatformInsights(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAllByPlatform(any()) }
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
