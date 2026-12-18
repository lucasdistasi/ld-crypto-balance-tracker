package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoRequest
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.service.external.CryptoServiceClient
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal

class CryptoServiceTest {

    private val cryptoServiceClientMock = mockk<CryptoServiceClient>()
    private val cryptoService = CryptoService(cryptoServiceClientMock)

    @Test
    fun `should retrieve crypto by CoinGecko and CoinMarketCap IDs`() {
        val crypto = cryptoResponse()

        every { cryptoServiceClientMock.retrieveCryptoByIds("tether", 825L) } returns crypto

        assertThat(cryptoService.retrieveCryptoByIds("tether", 825L)).isSameAs(crypto)
    }

    @Test
    fun `should retrieve crypto by CoinGecko ID`() {
        val crypto = cryptoResponse()
        every { cryptoServiceClientMock.retrieveCrypto("tether") } returns crypto

        assertThat(cryptoService.retrieveCryptoById("tether")).isSameAs(crypto)
    }

    @Test
    fun `should throw not found when crypto is missing by CoinGecko ID`() {
        every { cryptoServiceClientMock.retrieveCrypto("unknown") } returns null

        val exception = assertThrows<ResponseStatusException> {
            cryptoService.retrieveCryptoById("unknown")
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Crypto with id 'unknown' not found")
    }

    @Test
    fun `should retrieve all cryptos by IDs`() {
        val cryptos = listOf(cryptoResponse())

        every { cryptoServiceClientMock.retrieveAllByIds(setOf("tether")) } returns cryptos

        assertThat(cryptoService.retrieveAllByIds(setOf("tether"))).isSameAs(cryptos)
    }

    @Test
    fun `should build a request and save crypto`() {
        every { cryptoServiceClientMock.saveCrypto(CryptoRequest("tether", 825)) } returns Unit

        cryptoService.saveCrypto("tether", 825L)

        verify(exactly = 1) { cryptoServiceClientMock.saveCrypto(CryptoRequest("tether", 825)) }
    }

    @Test
    fun `should preserve CoinMarketCap IDs larger than Int max when saving crypto`() {
        val coinMarketCapId = 3_000_000_000L

        every {
            cryptoServiceClientMock.saveCrypto(CryptoRequest("bitcoin", coinMarketCapId))
        } returns Unit

        cryptoService.saveCrypto("bitcoin", coinMarketCapId)

        verify(exactly = 1) {
            cryptoServiceClientMock.saveCrypto(CryptoRequest("bitcoin", coinMarketCapId))
        }
    }

    @Test
    fun `should validate stored stablecoin`() {
        every { cryptoServiceClientMock.retrieveCrypto("tether") } returns cryptoResponse()

        cryptoService.validateIsStablecoin("tether")

        verify(exactly = 1) { cryptoServiceClientMock.retrieveCrypto("tether") }
    }

    @Test
    fun `should throw not found when validating an unstored stablecoin`() {
        every { cryptoServiceClientMock.retrieveCrypto("tether") } returns null

        val exception = assertThrows<ResponseStatusException> {
            cryptoService.validateIsStablecoin("tether")
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Crypto with id 'tether' not found")
    }

    @Test
    fun `should throw bad request when crypto is not a stablecoin`() {
        every { cryptoServiceClientMock.retrieveCrypto("bitcoin") } returns cryptoResponse(stablecoin = false)

        val exception = assertThrows<ResponseStatusException> {
            cryptoService.validateIsStablecoin("bitcoin")
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).isEqualTo("Crypto with id 'bitcoin' is not a stablecoin")
    }

    @Test
    fun `should validate stored non-stablecoin`() {
        every { cryptoServiceClientMock.retrieveCrypto("bitcoin") } returns cryptoResponse(stablecoin = false)

        cryptoService.validateIsNotStablecoin("bitcoin")

        verify(exactly = 1) { cryptoServiceClientMock.retrieveCrypto("bitcoin") }
    }

    @Test
    fun `should throw bad request when crypto is a stablecoin instead of a non-stablecoin`() {
        every { cryptoServiceClientMock.retrieveCrypto("tether") } returns cryptoResponse()

        val exception = assertThrows<ResponseStatusException> {
            cryptoService.validateIsNotStablecoin("tether")
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).isEqualTo("Crypto with id 'tether' is a stablecoin")
    }

    private fun cryptoResponse(stablecoin: Boolean = true) = CryptoResponse(
        name = "Tether",
        coingeckoId = "tether",
        symbol = "USDT",
        image = "usdt.png",
        price = Price(usd = BigDecimal.ONE, btc = null),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = stablecoin,
    )
}
