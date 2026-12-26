package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.CryptoGoalEntity
import com.distasilucas.cryptobalancetracker.entity.CryptoPriceTargetEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.CryptoHoldingDetails
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHolding
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHoldings
import com.distasilucas.cryptobalancetracker.model.StablecoinHolding
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.response.CryptoCatalogCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoCatalogResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoGoalRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoPriceTargetRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.UUID

class CryptoHoldingServiceTest {

    private val platformServiceMock = mockk<PlatformService>()
    private val cryptoServiceMock = mockk<CryptoService>()
    private val cryptoHoldingRepositoryMock = mockk<CryptoHoldingRepository>()
    private val cryptoGoalRepositoryMock = mockk<CryptoGoalRepository>()
    private val cryptoPriceTargetRepositoryMock = mockk<CryptoPriceTargetRepository>()
    private val cryptoHoldingService = CryptoHoldingService(
        platformServiceMock,
        cryptoServiceMock,
        cryptoHoldingRepositoryMock,
        cryptoGoalRepositoryMock,
        cryptoPriceTargetRepositoryMock,
    )

    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
    private val secondPlatformId = UUID.fromString("323e4567-e89b-12d3-a456-426614174000")
    private val holdingId = UUID.fromString("223e4567-e89b-12d3-a456-426614174000")
    private val platform = PlatformEntity(platformId, "BINANCE", "CEX")
    private val secondPlatform = PlatformEntity(secondPlatformId, "COINBASE", "CEX")
    private val command = UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal("100.0"), platformId)

    @Test
    fun `should retrieve holding details with crypto and platform metadata`() {
        val entity = CryptoHoldingEntity(
            id = holdingId,
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            holding = BigDecimal("0.5"),
            platform = platform,
        )
        val crypto = cryptoResponse(
            stablecoin = false,
            coingeckoId = "bitcoin",
            name = "Bitcoin",
            symbol = "BTC",
            image = "https://example.com/bitcoin.png",
        )

        every { cryptoHoldingRepositoryMock.findByIdWithPlatform(holdingId) } returns entity
        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(crypto)

        val result = cryptoHoldingService.getHoldingById(holdingId)

        assertThat(result)
            .usingRecursiveAssertion()
            .isEqualTo(
                CryptoHoldingDetails(
                    id = holdingId,
                    coinGeckoId = "bitcoin",
                    coinMarketCapId = 1L,
                    cryptoName = "Bitcoin",
                    cryptoTicker = "BTC",
                    cryptoImage = "https://example.com/bitcoin.png",
                    holding = BigDecimal("0.5"),
                    platformName = "BINANCE",
                )
            )
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findByIdWithPlatform(holdingId) }
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) }
    }

    @Test
    fun `should return 404 when holding does not exist without requesting crypto metadata`() {
        every { cryptoHoldingRepositoryMock.findByIdWithPlatform(holdingId) } returns null

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.getHoldingById(holdingId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Holding with id $holdingId not found")
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return 502 when crypto metadata is missing for an existing holding`() {
        val entity = CryptoHoldingEntity(
            id = holdingId,
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            holding = BigDecimal("0.5"),
            platform = platform,
        )

        every { cryptoHoldingRepositoryMock.findByIdWithPlatform(holdingId) } returns entity
        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns emptyList()

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.getHoldingById(holdingId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_GATEWAY)
        assertThat(exception.reason).isEqualTo("Crypto metadata unavailable for holding ID $holdingId")
    }

    @Test
    fun `should return unique positive crypto catalog entries across all platforms`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1L, "0.5"),
            holding("bitcoin", 1L, "0.25", secondPlatform),
            holding("ethereum", 1027L, "2", secondPlatform),
            holding("tether", 825L, "100"),
            holding("cardano", 2010L, "0"),
            holding("dogecoin", 74L, "-1", secondPlatform),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum", "tether"))
        } returns listOf(
            cryptoResponse(
                stablecoin = false,
                coingeckoId = "bitcoin",
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            cryptoResponse(
                stablecoin = true,
                coingeckoId = "tether",
                name = "Tether",
                symbol = "USDT",
            ),
        )

        val result = cryptoHoldingService.getCryptoCatalog()

        assertThat(result).isEqualTo(
            CryptoCatalogResponse(
                cryptos = listOf(
                    CryptoCatalogCryptoResponse(
                        coinGeckoId = "bitcoin",
                        coinMarketCapId = 1L,
                        name = "Bitcoin",
                        ticker = "BTC",
                        image = "https://example.com/bitcoin.png",
                    ),
                    CryptoCatalogCryptoResponse(
                        coinGeckoId = "ethereum",
                        coinMarketCapId = 1027L,
                        name = null,
                        ticker = null,
                        image = null,
                    ),
                    CryptoCatalogCryptoResponse(
                        coinGeckoId = "tether",
                        coinMarketCapId = 825L,
                        name = "Tether",
                        ticker = "USDT",
                        image = null,
                    ),
                ),
            ),
        )
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAllByPlatform(any()) }
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum", "tether")) }
        verify(exactly = 0) { cryptoGoalRepositoryMock.findAll() }
        verify(exactly = 0) { cryptoPriceTargetRepositoryMock.findAll() }
    }

    @Test
    fun `should include goal and price target cryptos in the catalog once when requested`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1L, "0.5"),
            holding("dogecoin", 74L, "10", secondPlatform),
        )
        every { cryptoGoalRepositoryMock.findAll() } returns listOf(
            CryptoGoalEntity(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                targetQuantity = BigDecimal("2"),
            ),
            CryptoGoalEntity(
                coinGeckoId = "ethereum",
                coinMarketCapId = 1027L,
                targetQuantity = BigDecimal("3"),
            ),
        )
        every { cryptoPriceTargetRepositoryMock.findAll() } returns listOf(
            CryptoPriceTargetEntity(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                targetPrice = BigDecimal("100000"),
            ),
            CryptoPriceTargetEntity(
                coinGeckoId = "ripple",
                coinMarketCapId = 52L,
                targetPrice = BigDecimal("5"),
            ),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "dogecoin", "ethereum", "ripple"))
        } returns listOf(
            cryptoResponse(
                stablecoin = false,
                coingeckoId = "bitcoin",
                name = "Bitcoin",
                symbol = "BTC",
            ),
            cryptoResponse(
                stablecoin = false,
                coingeckoId = "dogecoin",
                name = "Dogecoin",
                symbol = "DOGE",
            ),
            cryptoResponse(
                stablecoin = false,
                coingeckoId = "ethereum",
                name = "Ethereum",
                symbol = "ETH",
            ),
            cryptoResponse(
                stablecoin = false,
                coingeckoId = "ripple",
                name = "XRP",
                symbol = "XRP",
            ),
        )

        val result = cryptoHoldingService.getCryptoCatalog(includeTracked = true)

        assertThat(result.cryptos).containsExactly(
            CryptoCatalogCryptoResponse("bitcoin", 1L, "Bitcoin", "BTC", null),
            CryptoCatalogCryptoResponse("dogecoin", 74L, "Dogecoin", "DOGE", null),
            CryptoCatalogCryptoResponse("ethereum", 1027L, "Ethereum", "ETH", null),
            CryptoCatalogCryptoResponse("ripple", 52L, "XRP", "XRP", null),
        )
        assertThat(result.cryptos.count { it.coinGeckoId == "bitcoin" }).isEqualTo(1)
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 1) { cryptoGoalRepositoryMock.findAll() }
        verify(exactly = 1) { cryptoPriceTargetRepositoryMock.findAll() }
        verify(exactly = 1) {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "dogecoin", "ethereum", "ripple"))
        }
    }

    @Test
    fun `should filter catalog to a platform and include only positive holdings`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoHoldingRepositoryMock.findAllByPlatform(platform)
        } returns listOf(
            holding("tether", 825L, "100"),
            holding("usd-coin", 3408L, "0"),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("tether"))
        } returns listOf(cryptoResponse(stablecoin = true))

        val result = cryptoHoldingService.getCryptoCatalog(platformId)

        assertThat(result.cryptos).containsExactly(
            CryptoCatalogCryptoResponse(
                coinGeckoId = "tether",
                coinMarketCapId = 825L,
                name = "Tether",
                ticker = "USDT",
                image = null,
            ),
        )
        verify(exactly = 1) { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) }
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAllByPlatform(platform) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("tether")) }
    }

    @Test
    fun `should return an empty catalog without requesting metadata when no positive holdings exist`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1L, "0"),
            holding("ethereum", 1027L, "-1"),
        )

        assertThat(cryptoHoldingService.getCryptoCatalog())
            .isEqualTo(CryptoCatalogResponse(cryptos = emptyList()))

        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should fail when a tracked crypto has a conflicting CoinMarketCap ID`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(holding("bitcoin", 1L, "0.5"))
        every { cryptoGoalRepositoryMock.findAll() } returns listOf(
            CryptoGoalEntity(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 999L,
                targetQuantity = BigDecimal("2"),
            ),
        )
        every { cryptoPriceTargetRepositoryMock.findAll() } returns emptyList()

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.getCryptoCatalog(includeTracked = true)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR)
        assertThat(exception.reason)
            .isEqualTo("Conflicting CoinMarketCap IDs for crypto with CoinGecko ID 'bitcoin'")
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should reject includeTracked when a platform filter is supplied`() {
        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.getCryptoCatalog(platformId, includeTracked = true)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).isEqualTo("includeTracked cannot be used together with platformId")
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAllByPlatform(any()) }
        verify(exactly = 0) { cryptoGoalRepositoryMock.findAll() }
        verify(exactly = 0) { cryptoPriceTargetRepositoryMock.findAll() }
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should reject combining includeTracked with stablecoinsOnly`() {
        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.getCryptoCatalog(includeTracked = true, stablecoinsOnly = true)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason)
            .isEqualTo("includeTracked cannot be used together with stablecoinsOnly")
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 0) { cryptoGoalRepositoryMock.findAll() }
        verify(exactly = 0) { cryptoPriceTargetRepositoryMock.findAll() }
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should not query catalog holdings when requested platform does not exist`() {
        every {
            platformServiceMock.getPlatformEntityByIdOrThrow(platformId)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $platformId not found")

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.getCryptoCatalog(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAllByPlatform(any()) }
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return distinct positive stablecoin holdings and omit non-stablecoins and unknown metadata`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("tether", 825L, "100"),
            holding("tether", 825L, "50", secondPlatform),
            holding("usd-coin", 3408L, "25"),
            holding("bitcoin", 1L, "0.5"),
            holding("cardano", 2010L, "0"),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("tether", "usd-coin", "bitcoin"))
        } returns listOf(
            cryptoResponse(
                stablecoin = true,
                coingeckoId = "tether",
                name = "Tether",
                symbol = "USDT",
                image = "https://example.com/tether.png",
            ),
            cryptoResponse(
                stablecoin = false,
                coingeckoId = "bitcoin",
                name = "Bitcoin",
                symbol = "BTC",
            ),
        )

        val result = cryptoHoldingService.getCryptoCatalog(stablecoinsOnly = true)

        assertThat(result).isEqualTo(
            CryptoCatalogResponse(
                cryptos = listOf(
                    CryptoCatalogCryptoResponse(
                        coinGeckoId = "tether",
                        coinMarketCapId = 825L,
                        name = "Tether",
                        ticker = "USDT",
                        image = "https://example.com/tether.png",
                    ),
                ),
            ),
        )
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("tether", "usd-coin", "bitcoin")) }
    }

    @Test
    fun `should restrict stablecoin catalog to the requested platform`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoHoldingRepositoryMock.findAllByPlatform(platform)
        } returns listOf(
            holding("tether", 825L, "100"),
            holding("bitcoin", 1L, "0.5"),
            holding("usd-coin", 3408L, "0"),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("tether", "bitcoin"))
        } returns listOf(
            cryptoResponse(stablecoin = true),
            cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC"),
        )

        val result = cryptoHoldingService.getCryptoCatalog(platformId, stablecoinsOnly = true)

        assertThat(result.cryptos)
            .containsExactly(CryptoCatalogCryptoResponse("tether", 825L, "Tether", "USDT", null))
        verify(exactly = 1) { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) }
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAllByPlatform(platform) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("tether", "bitcoin")) }
    }

    @Test
    fun `should return an empty stablecoin catalog without requesting metadata when no positive holdings exist`() {
        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("tether", 825L, "0"),
            holding("usd-coin", 3408L, "-1"),
        )

        assertThat(cryptoHoldingService.getCryptoCatalog(stablecoinsOnly = true))
            .isEqualTo(CryptoCatalogResponse(cryptos = emptyList()))

        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should return positive holdings grouped by stablecoin type in one batch lookup`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoHoldingRepositoryMock.findAllByPlatform(platform)
        } returns listOf(
            holding("bitcoin", 1L, "0.5"),
            holding("tether", 825L, "100"),
            holding("cardano", 2010L, "0"),
            holding("dogecoin", 74L, "-1"),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "tether"))
        } returns listOf(
            cryptoResponse(
                stablecoin = false,
                coingeckoId = "bitcoin",
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            cryptoResponse(stablecoin = true),
        )

        val result = cryptoHoldingService.getTransactionHoldings(platformId)

        assertThat(result.sellableHoldings).containsExactly(
            CryptoTransactionHolding(
                "bitcoin",
                1L,
                "Bitcoin",
                "BTC",
                BigDecimal("0.5"),
                "https://example.com/bitcoin.png"
            )
        )
        assertThat(result.stablecoinHoldings)
            .containsExactly(CryptoTransactionHolding("tether", 825L, "Tether", "USDT", BigDecimal("100")))
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "tether")) }
        verify(exactly = 1) { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) }
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAllByPlatform(platform) }
    }

    @Test
    fun `should return stablecoin holdings for the platform`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoHoldingRepositoryMock.findAllByPlatform(platform)
        } returns listOf(
            holding("tether", 825L, "100"),
            holding("usd-coin", 3408L, "0"),
            holding("bitcoin", 1L, "0.5"),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("tether", "bitcoin"))
        } returns listOf(
            cryptoResponse(stablecoin = true),
            cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC"),
        )

        val result = cryptoHoldingService.getTransactionHoldings(platformId)

        assertThat(result.stablecoinHoldings)
            .containsExactly(CryptoTransactionHolding("tether", 825L, "Tether", "USDT", BigDecimal("100")))
        assertThat(result.sellableHoldings)
            .containsExactly(CryptoTransactionHolding("bitcoin", 1L, "Bitcoin", "BTC", BigDecimal("0.5")))
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("tether", "bitcoin")) }
    }

    @Test
    fun `should skip holdings missing crypto metadata and continue`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoHoldingRepositoryMock.findAllByPlatform(platform)
        } returns listOf(
            holding("bitcoin", 1L, "0.5"),
            holding("ethereum", 1027L, "2"),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum"))
        } returns listOf(
            cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC"),
        )

        val result = cryptoHoldingService.getTransactionHoldings(platformId)

        assertThat(result.sellableHoldings)
            .containsExactly(CryptoTransactionHolding("bitcoin", 1L, "Bitcoin", "BTC", BigDecimal("0.5")))
        assertThat(result.stablecoinHoldings).isEmpty()
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum")) }
    }

    @Test
    fun `should not retrieve crypto metadata when platform has no holdings`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every { cryptoHoldingRepositoryMock.findAllByPlatform(platform) } returns emptyList()

        assertThat(cryptoHoldingService.getTransactionHoldings(platformId))
            .isEqualTo(CryptoTransactionHoldings(emptyList(), emptyList()))

        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
        verify(exactly = 1) { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) }
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAllByPlatform(platform) }
    }

    @Test
    fun `should not query holdings when platform does not exist`() {
        every {
            platformServiceMock.getPlatformEntityByIdOrThrow(platformId)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $platformId not found")

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.getTransactionHoldings(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAllByPlatform(any()) }
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
    }

    @Test
    fun `should set stablecoin holding balance`() {
        val entity = CryptoHoldingEntity(holdingId, "tether", 825L, BigDecimal("100.0"), platform)

        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoServiceMock.retrieveCryptoByIds("tether", 825L)
        } returns cryptoResponse(stablecoin = true)
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        every {
            cryptoHoldingRepositoryMock.setHolding(any(), "tether", 825L, BigDecimal("100.0"), platformId)
        } returns Unit
        every {
            cryptoHoldingRepositoryMock.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform("tether", 825L, platform)
        } returns entity

        val result = cryptoHoldingService.upsertStablecoinHolding(command)

        assertThat(result)
            .usingRecursiveAssertion()
            .isEqualTo(StablecoinHolding(holdingId, "tether", 825L, BigDecimal("100.0"), platformId))
        verifyOrder {
            platformServiceMock.getPlatformEntityByIdOrThrow(platformId)
            cryptoServiceMock.retrieveCryptoByIds("tether", 825L)
            cryptoHoldingRepositoryMock.setHolding(any(), "tether", 825L, BigDecimal("100.0"), platformId)
            cryptoServiceMock.saveCrypto("tether", 825L)
            cryptoHoldingRepositoryMock.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform("tether", 825L, platform)
        }
    }

    @Test
    fun `should throw 404 when platform is not found and skip downstream calls`() {
        every {
            platformServiceMock.getPlatformEntityByIdOrThrow(platformId)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $platformId not found")

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.upsertStablecoinHolding(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoServiceMock.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.setHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should throw 404 when crypto not found downstream and skip saveCrypto and upsert`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoServiceMock.retrieveCryptoByIds("tether", 825L)
        } throws ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Crypto with coingeckoId 'tether' and coinMarketCapId '825' not found",
        )

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.upsertStablecoinHolding(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).contains("not found")
        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.setHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should throw 400 and skip saveCrypto and upsert when crypto is not stablecoin`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L)
        } returns cryptoResponse(stablecoin = false)

        val btcCommand = command.copy(coinGeckoId = "bitcoin", coinMarketCapId = 1L)

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.upsertStablecoinHolding(btcCommand)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("is not a stablecoin")
        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.setHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should propagate saveCrypto failure as ResponseStatusException`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoServiceMock.retrieveCryptoByIds("tether", 825L)
        } returns cryptoResponse(stablecoin = true)
        every {
            cryptoHoldingRepositoryMock.setHolding(any(), "tether", 825L, BigDecimal("100.0"), platformId)
        } returns Unit
        every { cryptoServiceMock.saveCrypto(any(), any()) } throws ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'",
        )

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.upsertStablecoinHolding(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
    }

    @Test
    fun `should not call saveCrypto when setHolding fails`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoServiceMock.retrieveCryptoByIds("tether", 825L)
        } returns cryptoResponse(stablecoin = true)
        every {
            cryptoHoldingRepositoryMock.setHolding(any(), "tether", 825L, BigDecimal("100.0"), platformId)
        } throws RuntimeException("DB failure")

        assertThrows<RuntimeException> {
            cryptoHoldingService.upsertStablecoinHolding(command)
        }

        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
    }

    private fun holding(
        coinGeckoId: String,
        coinMarketCapId: Long,
        quantity: String,
        platform: PlatformEntity = this.platform,
    ) = CryptoHoldingEntity(
        coinGeckoId = coinGeckoId,
        coinMarketCapId = coinMarketCapId,
        holding = BigDecimal(quantity),
        platform = platform,
    )

    private fun cryptoResponse(
        stablecoin: Boolean,
        coingeckoId: String = "tether",
        name: String = "Tether",
        symbol: String = "USDT",
        image: String? = null,
    ) = CryptoResponse(
        name = name,
        coingeckoId = coingeckoId,
        symbol = symbol,
        image = image,
        price = Price(usd = BigDecimal("1.00"), btc = null),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = stablecoin,
    )
}
