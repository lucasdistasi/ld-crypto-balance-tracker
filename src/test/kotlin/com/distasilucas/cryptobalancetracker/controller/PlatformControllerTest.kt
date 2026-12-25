package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.model.command.PlatformCommand
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.model.response.PlatformResponse
import com.distasilucas.cryptobalancetracker.service.PlatformService
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import java.util.UUID

class PlatformControllerTest {

    private val platformServiceMock = mockk<PlatformService>()
    private val platformController = PlatformController(platformServiceMock)

    private val platformUUID = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")

    @Test
    fun `should return platform by ID with status 200`() {
        val platform = PlatformEntity(platformUUID, "BINANCE", "CEX")
        val platformResponse = PlatformResponse(platformUUID, "BINANCE", "CEX", false, false)

        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformUUID) } returns platform
        every { platformServiceMock.hasAssociatedHoldings(platformUUID) } returns true

        val responseEntity = platformController.getPlatformById(platformUUID)

        assertThat(responseEntity)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.ok(platformResponse))
    }

    @Test
    fun `should return all platforms with status 200`() {
        val platform = PlatformEntity(platformUUID, "BINANCE", "CEX")
        val platformResponse = PlatformResponse(platformUUID, "BINANCE", "CEX", true, true)

        every { platformServiceMock.getAllPlatforms() } returns listOf(platform)
        every { platformServiceMock.findPlatformIdsWithAssociatedHoldings(listOf(platformUUID)) } returns emptySet()

        val responseEntity = platformController.getAllPlatforms()

        assertThat(responseEntity)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.ok(listOf(platformResponse)))
    }

    @Test
    fun `should return no content when there are no platforms`() {
        every { platformServiceMock.getAllPlatforms() } returns emptyList()

        val responseEntity = platformController.getAllPlatforms()

        assertThat(responseEntity)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.noContent().build<List<PlatformResponse>>())
    }

    @Test
    fun `should save platform with status 201`() {
        val platformRequest = PlatformRequest("BINANCE", PlatformType.CEX)
        val platformCommand = PlatformCommand("BINANCE", PlatformType.CEX)
        val platformEntity = PlatformEntity(platformUUID, "BINANCE", "CEX")
        val platformResponse = PlatformResponse(platformUUID, "BINANCE", "CEX", true, true)

        every { platformServiceMock.savePlatform(platformCommand) } returns platformEntity
        every { platformServiceMock.hasAssociatedHoldings(platformUUID) } returns false

        val responseEntity = platformController.savePlatform(platformRequest)

        assertThat(responseEntity)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.status(HttpStatus.CREATED).body(platformResponse))
    }

    @Test
    fun `should update platform with status 200`() {
        val platformRequest = PlatformRequest("COINBASE", PlatformType.DEX)
        val platformCommand = PlatformCommand("COINBASE", PlatformType.DEX)
        val platformEntity = PlatformEntity(platformUUID, "COINBASE", "DEX")
        val platformResponse = PlatformResponse(platformUUID, "COINBASE", "DEX", true, true)

        every { platformServiceMock.updatePlatform(platformUUID, platformCommand) } returns platformEntity
        every { platformServiceMock.hasAssociatedHoldings(platformUUID) } returns false

        val responseEntity = platformController.updatePlatform(platformUUID, platformRequest)

        assertThat(responseEntity)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.ok(platformResponse))
    }

    @Test
    fun `should delete platform with status 204`() {
        justRun { platformServiceMock.deletePlatform(platformUUID) }

        val responseEntity = platformController.deletePlatform(platformUUID)

        assertThat(responseEntity)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.noContent().build<Unit>())
    }
}
