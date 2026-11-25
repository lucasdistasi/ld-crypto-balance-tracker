package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.StablecoinHolding
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingResponse
import com.distasilucas.cryptobalancetracker.service.CryptoHoldingService
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import java.math.BigDecimal
import java.util.UUID

class CryptoHoldingControllerTest {

    private val cryptoHoldingServiceMock = mockk<CryptoHoldingService>()
    private val cryptoHoldingController = CryptoHoldingController(cryptoHoldingServiceMock)

    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
    private val holdingId = UUID.fromString("223e4567-e89b-12d3-a456-426614174000")

    @Test
    fun `should upsert stablecoin holding and return 201 with body`() {
        val request = StablecoinHoldingRequest(
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            quantity = BigDecimal("100.0"),
            platformId = platformId,
        )
        val command = UpsertStablecoinHoldingCommand(
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            quantity = BigDecimal("100.0"),
            platformId = platformId,
        )
        val holding = StablecoinHolding(
            id = holdingId,
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            holding = BigDecimal("100.0"),
            platformId = platformId,
        )
        val expectedResponse = CryptoHoldingResponse(
            id = holdingId,
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            holding = BigDecimal("100.0"),
            platformId = platformId,
        )

        every { cryptoHoldingServiceMock.upsertStablecoinHolding(command) } returns holding

        val responseEntity = cryptoHoldingController.upsertStablecoinHolding(request)

        assertThat(responseEntity)
            .usingRecursiveComparison()
            .isEqualTo(ResponseEntity.status(HttpStatus.CREATED).body(expectedResponse))
    }
}
