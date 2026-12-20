package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.constants.ALL_CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_CHANGES_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_CRYPTOS_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import com.distasilucas.cryptobalancetracker.service.external.TransactionServiceClient
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import java.math.BigDecimal
import java.util.UUID

class CryptoTransactionHoldingsCacheIntegrationTest : AbstractIntegrationTest() {

    @Autowired
    private lateinit var cryptoHoldingService: CryptoHoldingService

    @Autowired
    private lateinit var cryptoInsightsService: CryptoInsightsService

    @Autowired
    private lateinit var platformInsightsService: PlatformInsightsService

    @Autowired
    private lateinit var platformRepository: PlatformRepository

    @Autowired
    private lateinit var cacheManager: CacheManager

    @MockkBean
    private lateinit var cryptoServiceMock: CryptoService

    @MockkBean
    private lateinit var cryptoHoldingRepositoryMock: CryptoHoldingRepository

    @MockkBean
    private lateinit var transactionServiceClientMock: TransactionServiceClient

    @AfterEach
    fun clearCache() {
        cacheManager.getCache(CRYPTO_TRANSACTION_HOLDINGS_CACHE)?.clear()
        cacheManager.getCache(CRYPTO_INSIGHTS_CACHE)?.clear()
        cacheManager.getCache(ALL_CRYPTO_INSIGHTS_CACHE)?.clear()
        cacheManager.getCache(CRYPTO_DISTRIBUTION_CACHE)?.clear()
        cacheManager.getCache(PLATFORM_INSIGHTS_CACHE)?.clear()
        cacheManager.getCache(PLATFORM_DISTRIBUTION_CACHE)?.clear()
        cacheManager.getCache(PLATFORMS_BALANCE_INSIGHTS_CACHE)?.clear()
        cacheManager.getCache(PLATFORMS_CACHE)?.clear()
        cacheManager.getCache(TOP_CRYPTOS_CACHE)?.clear()
        cacheManager.getCache(CRYPTO_CHANGES_CACHE)?.clear()
    }

    @Test
    fun `should cache transaction holdings and evict them after a balance upsert`() {
        val platform = platformRepository.save(PlatformEntity("CACHE-${UUID.randomUUID()}", "CEX"))
        val platformId = platform.id!!
        val holdingId = UUID.randomUUID()
        val originalHolding = holding(platform, "100", holdingId)
        val updatedHolding = holding(platform, "125", holdingId)
        val tether = cryptoResponse()

        every {
            cryptoHoldingRepositoryMock.findAllByPlatform(match { it.id == platformId })
        } returnsMany listOf(
            listOf(originalHolding),
            listOf(updatedHolding),
        )
        every { cryptoServiceMock.retrieveAllByIds(setOf("tether")) } returns listOf(tether)

        val firstResult = cryptoHoldingService.getTransactionHoldings(platformId)
        val cachedResult = cryptoHoldingService.getTransactionHoldings(platformId)

        assertThat(firstResult.stablecoinHoldings.single().holding).isEqualByComparingTo("100")
        assertThat(cachedResult).isEqualTo(firstResult)
        verify(exactly = 1) {
            cryptoHoldingRepositoryMock.findAllByPlatform(match { it.id == platformId })
        }

        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns tether
        every {
            cryptoHoldingRepositoryMock.setHolding(any(), "tether", 825L, BigDecimal("125"), platformId)
        } returns Unit
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        every {
            cryptoHoldingRepositoryMock.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform(
                "tether",
                825L,
                match { it.id == platformId },
            )
        } returns updatedHolding

        cryptoHoldingService.upsertStablecoinHolding(
            UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal("125"), platformId),
        )

        val refreshedResult = cryptoHoldingService.getTransactionHoldings(platformId)

        assertThat(refreshedResult.stablecoinHoldings.single().holding).isEqualByComparingTo("125")
        verify(exactly = 2) {
            cryptoHoldingRepositoryMock.findAllByPlatform(match { it.id == platformId })
        }
    }

    @Test
    fun `should cache crypto insights and evict them after a stablecoin holding upsert`() {
        val platform = platformRepository.save(PlatformEntity("INSIGHTS-${UUID.randomUUID()}", "CEX"))
        val platformId = checkNotNull(platform.id)
        val holdingId = UUID.randomUUID()
        val originalHolding = holding(platform, "100", holdingId)
        val updatedHolding = holding(platform, "125", holdingId)
        val crypto = cryptoResponse()

        every {
            cryptoHoldingRepositoryMock.findAllByCoinGeckoId("tether")
        } returnsMany listOf(listOf(originalHolding), listOf(updatedHolding))
        every {
            cryptoHoldingRepositoryMock.findAllByPlatform(match { it.id == platformId })
        } returnsMany listOf(listOf(originalHolding), listOf(updatedHolding))
        every { cryptoHoldingRepositoryMock.findAll() } returnsMany listOf(
            listOf(originalHolding),
            listOf(originalHolding),
            listOf(updatedHolding),
            listOf(updatedHolding),
        )
        every { cryptoServiceMock.retrieveAllByIds(setOf("tether")) } returns listOf(crypto)

        val originalDetail = cryptoInsightsService.retrieveCryptoInsights("tether")
        assertThat(cryptoInsightsService.retrieveCryptoInsights("tether")).isEqualTo(originalDetail)
        assertThat(originalDetail.balances.usd).isEqualTo("100")

        val originalPlatformDetail = platformInsightsService.retrievePlatformInsights(platformId)
        assertThat(platformInsightsService.retrievePlatformInsights(platformId)).isEqualTo(originalPlatformDetail)
        assertThat(originalPlatformDetail.balances.usd).isEqualTo("100")

        val originalTopCrypto = cryptoInsightsService.retrieveTopCryptos().cryptos.single()
        assertThat(cryptoInsightsService.retrieveTopCryptos().cryptos).containsExactly(originalTopCrypto)
        assertThat(originalTopCrypto.balance).isEqualByComparingTo("100.00")

        val originalDistribution = cryptoInsightsService.retrieveCryptoDistribution()
        assertThat(cryptoInsightsService.retrieveCryptoDistribution()).isEqualTo(originalDistribution)
        assertThat(originalDistribution.balances.usd).isEqualTo("100")

        every {
            cryptoHoldingRepositoryMock.findAllWithPlatform()
        } returnsMany listOf(
            listOf(originalHolding),
            listOf(originalHolding),
            listOf(updatedHolding),
            listOf(updatedHolding),
        )

        val originalPlatformDistribution = platformInsightsService.retrievePlatformsDistribution()
        assertThat(platformInsightsService.retrievePlatformsDistribution()).isEqualTo(originalPlatformDistribution)
        assertThat(originalPlatformDistribution.balances.usd).isEqualTo("100")

        val originalPlatformsTable = platformInsightsService.retrievePlatformsBalanceInsights()
        assertThat(platformInsightsService.retrievePlatformsBalanceInsights()).isEqualTo(originalPlatformsTable)
        assertThat(originalPlatformsTable.platforms.single { it.id == platformId }.balances.usd).isEqualTo("100")

        val originalCryptoChanges = cryptoInsightsService.retrieveCryptoChanges()
        assertThat(cryptoInsightsService.retrieveCryptoChanges()).isEqualTo(originalCryptoChanges)

        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns crypto
        every {
            cryptoHoldingRepositoryMock.setHolding(any(), "tether", 825L, BigDecimal("125"), platformId)
        } returns Unit
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        every {
            cryptoHoldingRepositoryMock.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform(
                "tether",
                825L,
                match { it.id == platformId },
            )
        } returns updatedHolding

        cryptoHoldingService.upsertStablecoinHolding(
            UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal("125"), platformId),
        )

        val updatedDetail = cryptoInsightsService.retrieveCryptoInsights("tether")
        val updatedPlatformDetail = platformInsightsService.retrievePlatformInsights(platformId)
        val updatedTopCrypto = cryptoInsightsService.retrieveTopCryptos().cryptos.single()
        val updatedDistribution = cryptoInsightsService.retrieveCryptoDistribution()
        val updatedPlatformDistribution = platformInsightsService.retrievePlatformsDistribution()
        val updatedPlatformsTable = platformInsightsService.retrievePlatformsBalanceInsights()
        val updatedCryptoChanges = cryptoInsightsService.retrieveCryptoChanges()

        assertThat(updatedDetail.balances.usd).isEqualTo("125")
        assertThat(updatedPlatformDetail.balances.usd).isEqualTo("125")
        assertThat(updatedTopCrypto.balance).isEqualByComparingTo("125.00")
        assertThat(updatedDistribution.balances.usd).isEqualTo("125")
        assertThat(updatedPlatformDistribution.balances.usd).isEqualTo("125")
        assertThat(updatedPlatformsTable.platforms.single { it.id == platformId }.balances.usd).isEqualTo("125")
        assertThat(updatedCryptoChanges).isEqualTo(originalCryptoChanges)
        verify(exactly = 2) { cryptoHoldingRepositoryMock.findAllByCoinGeckoId("tether") }
        verify(exactly = 2) { cryptoHoldingRepositoryMock.findAllByPlatform(match { it.id == platformId }) }
        verify(exactly = 6) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 4) { cryptoHoldingRepositoryMock.findAllWithPlatform() }
        verify(exactly = 14) { cryptoServiceMock.retrieveAllByIds(setOf("tether")) }
    }

    @Test
    fun `should cache all crypto insights and evict them after a stablecoin holding upsert`() {
        val platform = platformRepository.save(PlatformEntity("ALL-INSIGHTS-${UUID.randomUUID()}", "CEX"))
        val platformId = checkNotNull(platform.id)
        val holdingId = UUID.randomUUID()
        val originalHolding = holding(platform, "100", holdingId)
        val updatedHolding = holding(platform, "125", holdingId)
        val crypto = cryptoResponse()

        every { cryptoHoldingRepositoryMock.findAll() } returnsMany listOf(
            listOf(originalHolding),
            listOf(updatedHolding),
        )
        every { cryptoServiceMock.retrieveAllByIds(setOf("tether")) } returns listOf(crypto)
        every { transactionServiceClientMock.retrieveHistoricalSummary(any()) } returns emptyMap()

        val original = cryptoInsightsService.retrieveAllCryptoInsights()
        assertThat(cryptoInsightsService.retrieveAllCryptoInsights()).isEqualTo(original)
        assertThat(original.cryptos.single().quantity).isEqualTo("100")

        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns crypto
        every {
            cryptoHoldingRepositoryMock.setHolding(any(), "tether", 825L, BigDecimal("125"), platformId)
        } returns Unit
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        every {
            cryptoHoldingRepositoryMock.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform(
                "tether",
                825L,
                match { it.id == platformId },
            )
        } returns updatedHolding

        cryptoHoldingService.upsertStablecoinHolding(
            UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal("125"), platformId),
        )

        val refreshed = cryptoInsightsService.retrieveAllCryptoInsights()

        assertThat(refreshed.cryptos.single().quantity).isEqualTo("125")
        verify(exactly = 2) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 2) { cryptoServiceMock.retrieveAllByIds(setOf("tether")) }
    }

    private fun holding(platform: PlatformEntity, quantity: String, id: UUID) = CryptoHoldingEntity(
        id = id,
        coinGeckoId = "tether",
        coinMarketCapId = 825L,
        holding = BigDecimal(quantity),
        platform = platform,
    )

    private fun cryptoResponse() = CryptoResponse(
        name = "Tether",
        coingeckoId = "tether",
        symbol = "USDT",
        image = null,
        price = Price(usd = BigDecimal.ONE, btc = null),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = true,
    )
}
