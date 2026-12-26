package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.constants.CEX_PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHoldings
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.model.command.PlatformCommand
import com.distasilucas.cryptobalancetracker.model.response.PlatformBalanceInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.justRun
import io.mockk.verify
import io.mockk.verifySequence
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import org.springframework.cache.interceptor.SimpleKey
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.Optional
import java.util.UUID
import kotlin.test.assertEquals

class PlatformServiceCacheIntegrationTest : AbstractIntegrationTest() {

    @Autowired
    private lateinit var platformService: PlatformService

    @Autowired
    private lateinit var cacheManager: CacheManager

    @MockkBean
    private lateinit var platformRepositoryMock: PlatformRepository

    @AfterEach
    fun clearAllCaches() {
        cacheManager.cacheNames.forEach { name ->
            cacheManager.getCache(name)?.invalidate()
        }
    }

    @Test
    fun `should cache all platforms when lookup is repeated`() {
        val platform = PlatformEntity(UUID.randomUUID(), "BINANCE", "CEX")

        every { platformRepositoryMock.findAll() } returns listOf(platform)

        val firstResult = platformService.getAllPlatforms()
        val secondResult = platformService.getAllPlatforms()

        assertThat(firstResult).extracting<String> { it.name }.containsExactly("BINANCE")
        assertThat(firstResult).extracting<String> { it.type }.containsExactly("CEX")
        assertThat(secondResult).extracting<String> { it.name }.containsExactly("BINANCE")
        assertThat(secondResult).extracting<String> { it.type }.containsExactly("CEX")
        verify(exactly = 1) { platformRepositoryMock.findAll() }
        assertThat(cacheManager.getCache(PLATFORMS_CACHE)?.get(SimpleKey.EMPTY)?.get()).isNotNull
    }

    @Test
    fun `should evict cached platforms after saving a platform`() {
        val existingPlatform = PlatformEntity(UUID.randomUUID(), "BINANCE", "CEX")
        val savedPlatform = PlatformEntity(UUID.randomUUID(), "COINBASE", "CEX")

        every {
            platformRepositoryMock.findAll()
        } returnsMany listOf(listOf(existingPlatform), listOf(existingPlatform, savedPlatform))
        every { platformRepositoryMock.findByNameIgnoreCase("COINBASE") } returns null
        every { platformRepositoryMock.save(any()) } returns savedPlatform

        cacheManager.getCache(PLATFORMS_BALANCE_INSIGHTS_CACHE)?.put(
            SimpleKey.EMPTY,
            listOf(
                PlatformBalanceInsightResponse(
                    id = existingPlatform.id!!,
                    name = existingPlatform.name,
                    type = existingPlatform.type,
                    balances = PlatformInsightsBalanceResponse(BigDecimal("100.00")),
                    allocationPercentage = 100.0,
                ),
            ),
        )
        assertEquals(1, platformService.getAllPlatforms().size)
        assertThat(platformService.getAllPlatforms())
            .extracting<String> { it.name }
            .containsExactly("BINANCE")

        platformService.savePlatform(PlatformCommand("COINBASE", PlatformType.CEX))

        assertEquals(2, platformService.getAllPlatforms().size)
        assertThat(platformService.getAllPlatforms())
            .extracting<String> { it.name }
            .containsExactly("BINANCE", "COINBASE")
        assertThat(cacheManager.getCache(PLATFORMS_BALANCE_INSIGHTS_CACHE)?.get(SimpleKey.EMPTY)).isNull()

        verifySequence {
            platformRepositoryMock.findAll()
            platformRepositoryMock.findByNameIgnoreCase("COINBASE")
            platformRepositoryMock.save(any())
            platformRepositoryMock.findAll()
        }
    }

    @Test
    fun `should cache platform entity when lookup is repeated`() {
        val id = UUID.randomUUID()
        val platform = PlatformEntity(id, "BINANCE", "CEX")

        every { platformRepositoryMock.findById(id) } returns Optional.of(platform)

        val firstResult = platformService.getPlatformEntityByIdOrThrow(id)
        val secondResult = platformService.getPlatformEntityByIdOrThrow(id)

        assertThat(firstResult.name).isEqualTo("BINANCE")
        assertThat(secondResult.id).isEqualTo(id)
        assertThat(secondResult.name).isEqualTo("BINANCE")
        assertThat(secondResult.type).isEqualTo("CEX")
        verify(exactly = 1) { platformRepositoryMock.findById(id) }
        verifySequence { platformRepositoryMock.findById(id) }
    }

    @Test
    fun `should cache CEX platform when lookup is repeated`() {
        val id = UUID.randomUUID()
        val platform = PlatformEntity(id, "BINANCE", "CEX")

        every { platformRepositoryMock.findById(id) } returns Optional.of(platform)

        val firstResult = platformService.getCEXPlatformOrThrow(id)
        val secondResult = platformService.getCEXPlatformOrThrow(id)

        assertThat(firstResult.name).isEqualTo("BINANCE")
        assertThat(secondResult.id).isEqualTo(id)
        assertThat(secondResult.name).isEqualTo("BINANCE")
        assertThat(secondResult.type).isEqualTo("CEX")
        verify(exactly = 1) { platformRepositoryMock.findById(id) }
        verifySequence { platformRepositoryMock.findById(id) }
    }

    @Test
    fun `should validate platform type when entity exists in general cache`() {
        val id = UUID.randomUUID()
        val platform = PlatformEntity(id, "LEDGER", "COLD_WALLET")

        every { platformRepositoryMock.findById(id) } returns Optional.of(platform)

        platformService.getPlatformEntityByIdOrThrow(id)

        val exception = assertThrows<ResponseStatusException> {
            platformService.getCEXPlatformOrThrow(id)
        }

        assertThat(exception.reason).isEqualTo("CEX Platform with id $id not found")
        assertThat(cacheManager.getCache(CEX_PLATFORM_BY_ID_CACHE)?.get(id.toString())).isNull()
        verify(exactly = 2) { platformRepositoryMock.findById(id) }
        verifySequence {
            platformRepositoryMock.findById(id)
            platformRepositoryMock.findById(id)
        }
    }

    @Test
    fun `should evict platform caches when updating a platform`() {
        val id = UUID.randomUUID()
        val platform = PlatformEntity(id, "BINANCE", "CEX")
        val updatedPlatform = PlatformEntity(id, "COINBASE", "DEX")

        every { platformRepositoryMock.findAll() } returnsMany listOf(listOf(platform), listOf(updatedPlatform))
        every {
            platformRepositoryMock.findById(id)
        } returnsMany listOf(
            Optional.of(platform),
            Optional.of(platform),
            Optional.of(updatedPlatform),
            Optional.of(updatedPlatform),
        )
        every { platformRepositoryMock.findByIdForUpdate(id) } returns platform
        every { platformRepositoryMock.hasAssociatedHoldings(id) } returns false
        every { platformRepositoryMock.findByNameIgnoreCaseAndIdNot("COINBASE", id) } returns null
        every { platformRepositoryMock.save(any()) } returns updatedPlatform

        // Prime the list, general platform, and CEX platform caches.
        platformService.getAllPlatforms()
        platformService.getPlatformEntityByIdOrThrow(id)
        platformService.getCEXPlatformOrThrow(id)

        val result = platformService.updatePlatform(id, PlatformCommand("COINBASE", PlatformType.DEX))

        assertThat(result.platform.name).isEqualTo("COINBASE")
        assertThat(result.platform.type).isEqualTo(PlatformType.DEX)
        assertThat(platformService.getAllPlatforms()).extracting<String> { it.name }.containsExactly("COINBASE")
        assertThat(platformService.getPlatformEntityByIdOrThrow(id).type).isEqualTo("DEX")
        assertThrows<ResponseStatusException> { platformService.getCEXPlatformOrThrow(id) }

        verifySequence {
            platformRepositoryMock.findAll()
            platformRepositoryMock.findById(id)
            platformRepositoryMock.findById(id)
            platformRepositoryMock.findByIdForUpdate(id)
            platformRepositoryMock.hasAssociatedHoldings(id)
            platformRepositoryMock.findByNameIgnoreCaseAndIdNot("COINBASE", id)
            platformRepositoryMock.save(any())
            platformRepositoryMock.findAll()
            platformRepositoryMock.findById(id)
            platformRepositoryMock.findById(id)
        }
    }

    @Test
    fun `should evict platform caches when deleting a platform`() {
        val id = UUID.randomUUID()
        val platform = PlatformEntity(id, "BINANCE", "CEX")

        every { platformRepositoryMock.findAll() } returnsMany listOf(listOf(platform), emptyList())
        every {
            platformRepositoryMock.findById(id)
        } returnsMany listOf(
            Optional.of(platform),
            Optional.of(platform),
            Optional.empty(),
            Optional.empty(),
        )
        every { platformRepositoryMock.findByIdForUpdate(id) } returns platform
        every { platformRepositoryMock.hasAssociatedHoldings(id) } returns false
        justRun { platformRepositoryMock.delete(platform) }

        // Prime the list, general platform, and CEX platform caches.
        platformService.getAllPlatforms()
        platformService.getPlatformEntityByIdOrThrow(id)
        platformService.getCEXPlatformOrThrow(id)
        cacheManager.getCache(CRYPTO_TRANSACTION_HOLDINGS_CACHE)
            ?.put(id.toString(), CryptoTransactionHoldings(emptyList(), emptyList()))
        platformService.deletePlatform(id)

        // All cached platform data must be evicted after deletion.
        assertThat(platformService.getAllPlatforms()).isEmpty()
        assertThrows<ResponseStatusException> { platformService.getPlatformEntityByIdOrThrow(id) }
        assertThrows<ResponseStatusException> { platformService.getCEXPlatformOrThrow(id) }
        assertThat(cacheManager.getCache(CRYPTO_TRANSACTION_HOLDINGS_CACHE)?.get(id.toString())).isNull()

        verifySequence {
            platformRepositoryMock.findAll()
            platformRepositoryMock.findById(id)
            platformRepositoryMock.findById(id)
            platformRepositoryMock.findByIdForUpdate(id)
            platformRepositoryMock.hasAssociatedHoldings(id)
            platformRepositoryMock.delete(platform)
            platformRepositoryMock.findAll()
            platformRepositoryMock.findById(id)
            platformRepositoryMock.findById(id)
        }
    }
}
