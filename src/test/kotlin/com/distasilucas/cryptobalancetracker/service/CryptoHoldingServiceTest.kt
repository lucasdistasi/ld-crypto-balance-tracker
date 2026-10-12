package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.service.external.CryptoServiceClient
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
    private val cryptoServiceClientMock = mockk<CryptoServiceClient>()
    private val cryptoHoldingRepositoryMock = mockk<CryptoHoldingRepository>()
    private val cryptoHoldingService = CryptoHoldingService(
        platformServiceMock,
        cryptoServiceClientMock,
        cryptoHoldingRepositoryMock
    )

    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
    private val holdingId = UUID.fromString("223e4567-e89b-12d3-a456-426614174000")
    private val platform = PlatformEntity(platformId, "BINANCE", "CEX")
    private val request = StablecoinHoldingRequest("tether", 825L, BigDecimal("100.0"), platformId)

    @Test
    fun `should upsert stablecoin holding`() {
        val entity = CryptoHoldingEntity(holdingId, "tether", 825L, BigDecimal("100.0"), platform)

        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoServiceClientMock.retrieveCryptoByIds("tether", 825L)
        } returns cryptoResponse(isStablecoin = true)
        every { cryptoServiceClientMock.saveCrypto(any()) } returns Unit
        every {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "tether", 825L, BigDecimal("100.0"), platformId)
        } returns Unit
        every {
            cryptoHoldingRepositoryMock.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform("tether", 825L, platform)
        } returns entity

        val result = cryptoHoldingService.upsertStablecoinHolding(request)

        assertThat(result).isSameAs(entity)
        verifyOrder {
            platformServiceMock.getPlatformEntityByIdOrThrow(platformId)
            cryptoServiceClientMock.retrieveCryptoByIds("tether", 825L)
            cryptoHoldingRepositoryMock.upsertHolding(any(), "tether", 825L, BigDecimal("100.0"), platformId)
            cryptoServiceClientMock.saveCrypto(match { it.coingeckoId == "tether" && it.coinMarketCapId == 825 })
            cryptoHoldingRepositoryMock.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform("tether", 825L, platform)
        }
    }

    @Test
    fun `should throw 404 when platform is not found and skip downstream calls`() {
        every {
            platformServiceMock.getPlatformEntityByIdOrThrow(platformId)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $platformId not found")

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.upsertStablecoinHolding(request)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoServiceClientMock.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoServiceClientMock.saveCrypto(any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.upsertHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should throw 404 when crypto not found downstream and skip saveCrypto and upsert`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoServiceClientMock.retrieveCryptoByIds("tether", 825L)
        } throws ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Crypto with coingeckoId 'tether' and coinMarketCapId '825' not found",
        )

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.upsertStablecoinHolding(request)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).contains("not found")
        verify(exactly = 0) { cryptoServiceClientMock.saveCrypto(any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.upsertHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should throw 400 and skip saveCrypto and upsert when crypto is not stablecoin`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoServiceClientMock.retrieveCryptoByIds("bitcoin", 1L)
        } returns cryptoResponse(isStablecoin = false)

        val btcRequest = request.copy(coinGeckoId = "bitcoin", coinMarketCapId = 1L)

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.upsertStablecoinHolding(btcRequest)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("is not a stablecoin")
        verify(exactly = 0) { cryptoServiceClientMock.saveCrypto(any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.upsertHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should propagate saveCrypto failure as ResponseStatusException`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoServiceClientMock.retrieveCryptoByIds("tether", 825L)
        } returns cryptoResponse(isStablecoin = true)
        every {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "tether", 825L, BigDecimal("100.0"), platformId)
        } returns Unit
        every { cryptoServiceClientMock.saveCrypto(any()) } throws ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'",
        )

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.upsertStablecoinHolding(request)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
    }

    @Test
    fun `should not call saveCrypto when upsertHolding fails`() {
        every { platformServiceMock.getPlatformEntityByIdOrThrow(platformId) } returns platform
        every {
            cryptoServiceClientMock.retrieveCryptoByIds("tether", 825L)
        } returns cryptoResponse(isStablecoin = true)
        every {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "tether", 825L, BigDecimal("100.0"), platformId)
        } throws RuntimeException("DB failure")

        assertThrows<RuntimeException> {
            cryptoHoldingService.upsertStablecoinHolding(request)
        }

        verify(exactly = 0) { cryptoServiceClientMock.saveCrypto(any()) }
    }

    private fun cryptoResponse(isStablecoin: Boolean) = CryptoResponse(
        name = "Tether",
        coingeckoId = "tether",
        symbol = "USDT",
        image = null,
        price = "1.00",
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        isStablecoin = isStablecoin,
    )
}
