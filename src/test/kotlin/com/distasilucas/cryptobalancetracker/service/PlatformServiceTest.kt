package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import io.mockk.*
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException

class PlatformServiceTest {

    private val platformRepositoryMock = mockk<PlatformRepository>()
    private val platformService = PlatformService(platformRepositoryMock)

    @Test
    fun `should save platform when it does not exist`() {
        val platformRequest = PlatformRequest("BINANCE")
        val platformEntity = PlatformEntity("BINANCE")
        val entitySlot = slot<PlatformEntity>()

        every { platformRepositoryMock.findByNameIgnoreCase("BINANCE") } returns null
        every { platformRepositoryMock.save(capture(entitySlot)) } returns platformEntity

        val result = platformService.savePlatform(platformRequest)

        assertThat(result.name).isEqualTo("BINANCE")
        assertThat(entitySlot.captured.name).isEqualTo("BINANCE")
        verify(exactly = 1) { platformRepositoryMock.save(entitySlot.captured) }
    }

    @Test
    fun `should throw ResponseStatusException with Conflict when platform already exists`() {
        val platformRequest = PlatformRequest("BINANCE")
        val existingPlatform = PlatformEntity("BINANCE")

        every { platformRepositoryMock.findByNameIgnoreCase("BINANCE") } returns existingPlatform

        val exception = assertThrows<ResponseStatusException> {
            platformService.savePlatform(platformRequest)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).isEqualTo("Platform with name 'BINANCE' already exists")
        verify(exactly = 0) { platformRepositoryMock.save(any()) }
    }
}
