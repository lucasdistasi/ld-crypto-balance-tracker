package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.constants.CEX_PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.verify
import io.mockk.verifySequence
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import org.springframework.web.server.ResponseStatusException
import java.util.Optional
import java.util.UUID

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
}
