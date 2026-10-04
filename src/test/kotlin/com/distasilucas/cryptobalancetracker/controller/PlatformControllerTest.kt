package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.model.response.PlatformResponse
import com.distasilucas.cryptobalancetracker.service.PlatformService
import io.mockk.every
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
    fun `should save platform with status 201`() {
        val platformRequest = PlatformRequest("BINANCE", PlatformType.CEX)
        val platformEntity = PlatformEntity(platformUUID, "BINANCE", "CEX")
        val platformResponse = PlatformResponse(platformUUID, "BINANCE", "CEX")

        every { platformServiceMock.savePlatform(platformRequest) } returns platformEntity

        val responseEntity = platformController.savePlatform(platformRequest)

        assertThat(responseEntity)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.status(HttpStatus.CREATED).body(platformResponse))
    }
}
