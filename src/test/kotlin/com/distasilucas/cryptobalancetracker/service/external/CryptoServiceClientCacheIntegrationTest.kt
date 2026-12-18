package com.distasilucas.cryptobalancetracker.service.external

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.constants.CRYPTOS_BY_IDS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_BY_IDS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_24H_GAINER_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_24H_PERFORMERS_CACHE
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.external.crypto.TopPerformers24hResponse
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.body
import org.springframework.web.util.UriBuilder
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.exc.InvalidFormatException
import java.math.BigDecimal
import java.net.URI
import java.util.function.Function

class CryptoServiceClientCacheIntegrationTest : AbstractIntegrationTest() {

    @MockkBean(name = "cryptoServiceRestClient")
    private lateinit var cryptoServiceRestClientMock: RestClient

    @Autowired
    private lateinit var cryptoServiceClient: CryptoServiceClient

    @Autowired
    private lateinit var cacheManager: CacheManager

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    private val requestHeadersSpecMock = mockk<RestClient.RequestHeadersUriSpec<*>>()
    private val responseMock = mockk<RestClient.ResponseSpec>()

    @AfterEach
    fun clearCaches() {
        listOf(
            CRYPTO_BY_ID_CACHE,
            CRYPTO_BY_IDS_CACHE,
            CRYPTOS_BY_IDS_CACHE,
            TOP_24H_GAINER_CACHE,
            TOP_24H_PERFORMERS_CACHE,
        ).forEach { cacheManager.getCache(it)?.invalidate() }
    }

    @Test
    fun `should cache non-null result from retrieveCrypto`() {
        val expected = cryptoResponse("bitcoin")

        every { cryptoServiceRestClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri("/v1/cryptos/{id}", "bitcoin") } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } returns expected

        assertThat(cryptoServiceClient.retrieveCrypto("bitcoin")).isEqualTo(expected)
        assertThat(cryptoServiceClient.retrieveCrypto("bitcoin")).isEqualTo(expected)

        verify(exactly = 1) { cryptoServiceRestClientMock.get() }
    }

    @Test
    fun `should deserialize price object and stablecoin from ld-crypto-service response`() {
        val json = """
            {
              "name": "Tether",
              "id": "tether",
              "symbol": "USDT",
              "image": null,
              "price": {
                "usd": "1.00",
                "btc": "0.000018"
              },
              "priceChange": {
                "changePercentageIn1h": 0.0,
                "changePercentageIn24h": 0.0,
                "changePercentageIn7d": 0.0,
                "changePercentageIn30d": 0.0
              },
              "stablecoin": true
            }
        """

        val result = objectMapper.readValue(json, CryptoResponse::class.java)

        assertThat(result.stablecoin).isTrue()
        assertThat(result.price.usd).isEqualByComparingTo("1.00")
        assertThat(result.price.btc).isEqualByComparingTo("0.000018")
    }

    @Test
    fun `should deserialize null btc price from ld-crypto-service response`() {
        val json = """
            {
              "name": "Tether",
              "id": "tether",
              "symbol": "USDT",
              "image": null,
              "price": {
                "usd": "1.00",
                "btc": null
              },
              "priceChange": {
                "changePercentageIn1h": 0.0,
                "changePercentageIn24h": 0.0,
                "changePercentageIn7d": 0.0,
                "changePercentageIn30d": 0.0
              },
              "stablecoin": true
            }
        """

        val result = objectMapper.readValue(json, CryptoResponse::class.java)

        assertThat(result.price.usd).isEqualByComparingTo("1.00")
        assertThat(result.price.btc).isNull()
    }

    @Test
    fun `should fail to deserialize malformed USD price from ld-crypto-service`() {
        val json = """
            {
              "name": "Tether",
              "id": "tether",
              "symbol": "USDT",
              "image": null,
              "price": {
                "usd": "not-a-price",
                "btc": null
              },
              "priceChange": {
                "changePercentageIn1h": 0.0,
                "changePercentageIn24h": 0.0,
                "changePercentageIn7d": 0.0,
                "changePercentageIn30d": 0.0
              },
              "stablecoin": true
            }
        """

        assertThrows<InvalidFormatException> { objectMapper.readValue(json, CryptoResponse::class.java) }
    }

    @Test
    fun `should not cache null from retrieveCrypto and should not throw`() {
        val id = "missing-crypto"
        val notFound = HttpClientErrorException.create(
            HttpStatus.NOT_FOUND,
            "Not Found",
            HttpHeaders(),
            ByteArray(0),
            null,
        )

        every { cryptoServiceRestClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri("/v1/cryptos/{id}", id) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } throws notFound

        assertThat(cryptoServiceClient.retrieveCrypto(id)).isNull()
        assertThat(cryptoServiceClient.retrieveCrypto(id)).isNull()

        verify(exactly = 2) { cryptoServiceRestClientMock.get() }
        verify(exactly = 2) { responseMock.body<CryptoResponse>() }
    }

    @Test
    fun `should cache non-null result from retrieveCryptoByIds using both ids in the key`() {
        val responses = listOf(
            cryptoResponse("bitcoin"),
            cryptoResponse("ethereum"),
            cryptoResponse("bitcoin", symbol = "btc-alternate"),
        )

        every { cryptoServiceRestClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>()) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } returnsMany responses

        val bitcoinByCoinGeckoId = cryptoServiceClient.retrieveCryptoByIds("bitcoin", 1L)
        val ethereumByCoinGeckoId = cryptoServiceClient.retrieveCryptoByIds("ethereum", 1L)
        val bitcoinByCoinMarketCapId = cryptoServiceClient.retrieveCryptoByIds("bitcoin", 1027L)

        assertThat(cryptoServiceClient.retrieveCryptoByIds("bitcoin", 1L)).isEqualTo(bitcoinByCoinGeckoId)
        assertThat(cryptoServiceClient.retrieveCryptoByIds("ethereum", 1L)).isEqualTo(ethereumByCoinGeckoId)
        assertThat(cryptoServiceClient.retrieveCryptoByIds("bitcoin", 1027L)).isEqualTo(bitcoinByCoinMarketCapId)
        assertThat(bitcoinByCoinGeckoId.coingeckoId).isEqualTo("bitcoin")
        assertThat(ethereumByCoinGeckoId.coingeckoId).isEqualTo("ethereum")
        assertThat(bitcoinByCoinMarketCapId.symbol).isEqualTo("btc-alternate")

        verify(exactly = 3) { cryptoServiceRestClientMock.get() }
    }

    @Test
    fun `should cache non-empty results from retrieveAllByIds regardless of set order`() {
        val ids = setOf("bitcoin", "ethereum")
        val expected = listOf(cryptoResponse("bitcoin"), cryptoResponse("ethereum"))

        every { cryptoServiceRestClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>()) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body(any<ParameterizedTypeReference<List<CryptoResponse>>>()) } returns expected

        assertThat(cryptoServiceClient.retrieveAllByIds(ids)).isEqualTo(expected)
        assertThat(cryptoServiceClient.retrieveAllByIds(linkedSetOf("ethereum", "bitcoin"))).isEqualTo(expected)

        verify(exactly = 1) { cryptoServiceRestClientMock.get() }
    }

    @Test
    fun `should cache an empty list from retrieveAllByIds`() {
        val ids = setOf("bitcoin", "ethereum")

        every { cryptoServiceRestClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>()) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body(any<ParameterizedTypeReference<List<CryptoResponse>>>()) } returns emptyList()

        assertThat(cryptoServiceClient.retrieveAllByIds(ids)).isEmpty()
        assertThat(cryptoServiceClient.retrieveAllByIds(ids)).isEmpty()

        verify(exactly = 1) { cryptoServiceRestClientMock.get() }
    }

    @Test
    fun `should not cache null from retrieveTop24hGainer and should not throw`() {
        every { cryptoServiceRestClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>()) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } returns null

        assertThat(cryptoServiceClient.retrieveTop24hGainer(setOf("bitcoin", "ethereum"))).isNull()
        assertThat(cryptoServiceClient.retrieveTop24hGainer(setOf("bitcoin", "ethereum"))).isNull()

        verify(exactly = 2) { cryptoServiceRestClientMock.get() }
        verify(exactly = 2) { responseMock.body<CryptoResponse>() }
    }

    @Test
    fun `should cache non-null result from retrieveTop24hGainer regardless of set order`() {
        val ids = setOf("bitcoin", "ethereum")
        val expected = cryptoResponse("ethereum")

        every { cryptoServiceRestClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>()) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } returns expected

        assertThat(cryptoServiceClient.retrieveTop24hGainer(ids)).isEqualTo(expected)
        assertThat(cryptoServiceClient.retrieveTop24hGainer(linkedSetOf("ethereum", "bitcoin"))).isEqualTo(expected)

        verify(exactly = 1) { cryptoServiceRestClientMock.get() }
    }

    @Test
    fun `should cache top performers regardless of set order`() {
        val expected = TopPerformers24hResponse(
            best = cryptoResponse("solana"),
            worst = cryptoResponse("ethereum"),
        )

        every { cryptoServiceRestClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>()) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<TopPerformers24hResponse>() } returns expected

        assertThat(cryptoServiceClient.retrieveTopPerformers24h(linkedSetOf("bitcoin", "ethereum")))
            .isEqualTo(expected)
        assertThat(cryptoServiceClient.retrieveTopPerformers24h(linkedSetOf("ethereum", "bitcoin")))
            .isEqualTo(expected)

        verify(exactly = 1) { cryptoServiceRestClientMock.get() }
    }

    private fun cryptoResponse(
        id: String,
        symbol: String = id,
    ) = CryptoResponse(
        name = id.replaceFirstChar(Char::uppercase),
        coingeckoId = id,
        symbol = symbol,
        image = "$id.png",
        price = Price(usd = BigDecimal("50000.00"), btc = null),
        priceChange = PriceChange(
            changePercentageIn1h = 0.1,
            changePercentageIn24h = 1.5,
            changePercentageIn7d = 5.0,
            changePercentageIn30d = 12.0,
        ),
        stablecoin = false,
    )
}
