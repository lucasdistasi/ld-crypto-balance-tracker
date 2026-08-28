package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

class PlatformServiceIntegrationTest : AbstractIntegrationTest() {

    @Autowired
    private lateinit var platformService: PlatformService

    @Autowired
    private lateinit var platformRepository: PlatformRepository

    @BeforeEach
    fun setUp() {
        platformRepository.deleteAll()
    }

    @Test
    fun `should save platform when it does not exist`() {
        val result = platformService.savePlatform(PlatformRequest("Binance"))

        assertThat(result.name).isEqualTo("BINANCE")
        assertThat(platformRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should throw conflict when platform already exists with different casing`() {
        platformRepository.save(PlatformEntity("binance"))

        val exception = assertThrows<ResponseStatusException> {
            platformService.savePlatform(PlatformRequest("BINANCE"))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).isEqualTo("Platform with name 'BINANCE' already exists")
    }

    @Test
    fun `findByNameIgnoreCase should match stored platform regardless of casing`() {
        platformRepository.save(PlatformEntity("Binance"))

        assertThat(platformRepository.findByNameIgnoreCase("binance")).isNotNull
        assertThat(platformRepository.findByNameIgnoreCase("BINANCE")).isNotNull
        assertThat(platformRepository.findByNameIgnoreCase("BiNaNcE")).isNotNull
        assertThat(platformRepository.findByNameIgnoreCase("coinbase")).isNull()
    }

    @Test
    fun `should save a different platform without conflict`() {
        platformRepository.save(PlatformEntity("Binance"))

        val result = platformService.savePlatform(PlatformRequest("Coinbase"))

        assertThat(result.name).isEqualTo("COINBASE")
        assertThat(platformRepository.count()).isEqualTo(2)
    }

    @Test
    fun `should return platform when id exists`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE"))

        val result = platformService.getPlatformEntityById(platform.id!!)

        assertThat(result.id).isEqualTo(platform.id)
        assertThat(result.name).isEqualTo("BINANCE")
    }

    @Test
    fun `should throw not found when platform id does not exist`() {
        val platformId = UUID.randomUUID()

        val exception = assertThrows<ResponseStatusException> {
            platformService.getPlatformEntityById(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Platform with id $platformId not found")
    }
}
