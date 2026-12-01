package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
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
    private lateinit var platformRepository: PlatformRepository

    @Autowired
    private lateinit var cacheManager: CacheManager

    @MockkBean
    private lateinit var cryptoServiceMock: CryptoService

    @MockkBean
    private lateinit var cryptoHoldingRepositoryMock: CryptoHoldingRepository

    @AfterEach
    fun clearCache() {
        cacheManager.getCache(CRYPTO_TRANSACTION_HOLDINGS_CACHE)?.clear()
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
        price = "1.00",
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        isStablecoin = true,
    )
}
