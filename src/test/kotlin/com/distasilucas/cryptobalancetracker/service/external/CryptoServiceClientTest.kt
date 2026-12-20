package com.distasilucas.cryptobalancetracker.service.external

import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoRequest
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.external.crypto.TopPerformers24hResponse
import io.mockk.Called
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifySequence
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.body
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.UriBuilder
import org.springframework.web.util.UriComponentsBuilder
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.JsonNode
import java.math.BigDecimal
import java.net.URI
import java.util.function.Function

class CryptoServiceClientTest {

    private val restClientMock = mockk<RestClient>()
    private val requestHeadersSpecMock = mockk<RestClient.RequestHeadersUriSpec<*>>()
    private val requestBodySpecMock = mockk<RestClient.RequestBodyUriSpec>()
    private val responseMock = mockk<RestClient.ResponseSpec>()
    private val objectMapperMock = mockk<ObjectMapper>()
    private val cryptoServiceClient = CryptoServiceClient(restClientMock, objectMapperMock)

    @Test
    fun `should return crypto from ld-crypto-service`() {
        val expectedResponse = cryptoResponseFixture()

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri("/v1/cryptos/{id}", "bitcoin") } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } returns expectedResponse

        val result = cryptoServiceClient.retrieveCrypto("bitcoin")

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(expectedResponse)
        verifySequence {
            restClientMock.get()
            requestHeadersSpecMock.uri("/v1/cryptos/{id}", "bitcoin")
            requestHeadersSpecMock.retrieve()
            responseMock.body<CryptoResponse>()
        }
    }

    @Test
    fun `should return null when ld-crypto-service returns null body for retrieveCrypto`() {
        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri("/v1/cryptos/{id}", "bitcoin") } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } returns null

        val result = cryptoServiceClient.retrieveCrypto("bitcoin")

        assertThat(result).isNull()
        verifySequence {
            restClientMock.get()
            requestHeadersSpecMock.uri("/v1/cryptos/{id}", "bitcoin")
            requestHeadersSpecMock.retrieve()
            responseMock.body<CryptoResponse>()
        }
    }

    @Test
    fun `should return cryptos from ld-crypto-service for ids`() {
        val expectedResponse = listOf(
            cryptoResponseFixture(id = "bitcoin", name = "Bitcoin", symbol = "btc"),
            cryptoResponseFixture(id = "ethereum", name = "Ethereum", symbol = "eth", price = BigDecimal("3000.00"))
        )
        val uriFunctionSlot = slot<Function<UriBuilder, URI>>()

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(capture(uriFunctionSlot)) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every {
            responseMock.body(any<ParameterizedTypeReference<List<CryptoResponse>>>())
        } returns expectedResponse

        val result = cryptoServiceClient.retrieveAllByIds(setOf("bitcoin", "ethereum"))
        val builtUri = uriFunctionSlot.captured.apply(UriComponentsBuilder.newInstance())

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(expectedResponse)
        assertThat(builtUri.toString()).isEqualTo("/v1/cryptos?ids=bitcoin,ethereum")
        verifySequence {
            restClientMock.get()
            requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>())
            requestHeadersSpecMock.retrieve()
            responseMock.body(any<ParameterizedTypeReference<List<CryptoResponse>>>())
        }
    }

    @Test
    fun `should return empty list when ids is empty and not call rest client for retrieveAllByIds`() {
        val result = cryptoServiceClient.retrieveAllByIds(emptySet())

        assertThat(result).isEmpty()
        verify { restClientMock wasNot Called }
    }

    @Test
    fun `should return empty list when body is null for retrieveAllByIds`() {
        val uriFunctionSlot = slot<Function<UriBuilder, URI>>()

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(capture(uriFunctionSlot)) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body(any<ParameterizedTypeReference<List<CryptoResponse>>>()) } returns null

        val result = cryptoServiceClient.retrieveAllByIds(setOf("bitcoin", "ethereum"))

        assertThat(result).isEmpty()
        verifySequence {
            restClientMock.get()
            requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>())
            requestHeadersSpecMock.retrieve()
            responseMock.body(any<ParameterizedTypeReference<List<CryptoResponse>>>())
        }
    }

    @Test
    fun `should POST crypto to ld-crypto-service for saveCrypto`() {
        val request = CryptoRequest(
            coingeckoId = "bitcoin",
            coinMarketCapId = 1
        )

        every { restClientMock.post() } returns requestBodySpecMock
        every { requestBodySpecMock.uri("/v1/cryptos") } returns requestBodySpecMock
        every { requestBodySpecMock.body(request) } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every { responseMock.toBodilessEntity() } returns ResponseEntity.created(URI.create("/v1/cryptos/bitcoin")).build()

        cryptoServiceClient.saveCrypto(request)

        verifySequence {
            restClientMock.post()
            requestBodySpecMock.uri("/v1/cryptos")
            requestBodySpecMock.body(request)
            requestBodySpecMock.retrieve()
            responseMock.toBodilessEntity()
        }
    }

    @Test
    fun `should throw ResponseStatusException NOT_FOUND with downstream detail when ld-crypto-service returns 404 for saveCrypto`() {
        val request = CryptoRequest(coingeckoId = "bitcoin", coinMarketCapId = 1)
        val body = """{"type":"about:blank","title":"Not Found","status":404,"detail":"coingeckoId: 'bitcoin' not found"}"""
        val httpException = HttpClientErrorException.create(
            HttpStatus.NOT_FOUND,
            "Not Found",
            HttpHeaders(),
            body.toByteArray(),
            null
        )
        val detailNodeMock = mockk<JsonNode>()
        val rootNodeMock = mockk<JsonNode>()

        every { restClientMock.post() } returns requestBodySpecMock
        every { requestBodySpecMock.uri("/v1/cryptos") } returns requestBodySpecMock
        every { requestBodySpecMock.body(request) } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every { responseMock.toBodilessEntity() } throws httpException
        every { objectMapperMock.readTree(body) } returns rootNodeMock
        every { rootNodeMock.get("detail") } returns detailNodeMock
        every { detailNodeMock.asString() } returns "coingeckoId: 'bitcoin' not found"

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.saveCrypto(request)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
        assertEquals("coingeckoId: 'bitcoin' not found", exception.reason)
        verifySequence {
            restClientMock.post()
            requestBodySpecMock.uri("/v1/cryptos")
            requestBodySpecMock.body(request)
            requestBodySpecMock.retrieve()
            responseMock.toBodilessEntity()
            objectMapperMock.readTree(body)
            rootNodeMock.get("detail")
            detailNodeMock.asString()
        }
    }

    @Test
    fun `should throw ResponseStatusException NOT_FOUND with statusText when 404 body is JSON without detail field for saveCrypto`() {
        val request = CryptoRequest(coingeckoId = "bitcoin", coinMarketCapId = 1)
        val body = """{"type":"about:blank","title":"Not Found","status":404}"""
        val httpException = HttpClientErrorException.create(
            HttpStatus.NOT_FOUND,
            "Not Found",
            HttpHeaders(),
            body.toByteArray(),
            null
        )
        val rootNodeMock = mockk<JsonNode>()

        every { restClientMock.post() } returns requestBodySpecMock
        every { requestBodySpecMock.uri("/v1/cryptos") } returns requestBodySpecMock
        every { requestBodySpecMock.body(request) } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every { responseMock.toBodilessEntity() } throws httpException
        every { objectMapperMock.readTree(body) } returns rootNodeMock
        every { rootNodeMock.get("detail") } returns null

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.saveCrypto(request)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
        assertEquals("Not Found", exception.reason)
        verifySequence {
            restClientMock.post()
            requestBodySpecMock.uri("/v1/cryptos")
            requestBodySpecMock.body(request)
            requestBodySpecMock.retrieve()
            responseMock.toBodilessEntity()
            objectMapperMock.readTree(body)
            rootNodeMock.get("detail")
        }
    }

    @Test
    fun `should throw ResponseStatusException NOT_FOUND with statusText when 404 body is not valid JSON for saveCrypto`() {
        val request = CryptoRequest(coingeckoId = "bitcoin", coinMarketCapId = 1)
        val body = "not-json"
        val httpException = HttpClientErrorException.create(
            HttpStatus.NOT_FOUND,
            "Not Found",
            HttpHeaders(),
            body.toByteArray(),
            null
        )

        every { restClientMock.post() } returns requestBodySpecMock
        every { requestBodySpecMock.uri("/v1/cryptos") } returns requestBodySpecMock
        every { requestBodySpecMock.body(request) } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every { responseMock.toBodilessEntity() } throws httpException
        every { objectMapperMock.readTree(body) } throws RuntimeException("Invalid JSON")

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.saveCrypto(request)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
        assertEquals("Not Found", exception.reason)
        verifySequence {
            restClientMock.post()
            requestBodySpecMock.uri("/v1/cryptos")
            requestBodySpecMock.body(request)
            requestBodySpecMock.retrieve()
            responseMock.toBodilessEntity()
            objectMapperMock.readTree(body)
        }
    }

    @Test
    fun `should rethrow HttpClientErrorException when ld-crypto-service returns non-404 4xx for saveCrypto`() {
        val request = CryptoRequest(coingeckoId = "bitcoin", coinMarketCapId = 1)
        val httpException = HttpClientErrorException.create(
            HttpStatus.BAD_REQUEST,
            "Bad Request",
            HttpHeaders(),
            """{"detail":"invalid coinMarketCapId"}""".toByteArray(),
            null
        )

        every { restClientMock.post() } returns requestBodySpecMock
        every { requestBodySpecMock.uri("/v1/cryptos") } returns requestBodySpecMock
        every { requestBodySpecMock.body(request) } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every { responseMock.toBodilessEntity() } throws httpException

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.saveCrypto(request)
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verifySequence {
            restClientMock.post()
            requestBodySpecMock.uri("/v1/cryptos")
            requestBodySpecMock.body(request)
            requestBodySpecMock.retrieve()
            responseMock.toBodilessEntity()
        }
    }

    @Test
    fun `saveCrypto should translate downstream 400 BAD_REQUEST into ResponseStatusException with detail`() {
        val request = CryptoRequest(coingeckoId = "bitcoin", coinMarketCapId = 1)
        val body = """{"type":"about:blank","title":"Bad Request","status":400,"detail":"Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'"}"""
        val httpException = HttpClientErrorException.create(
            HttpStatus.BAD_REQUEST,
            "Bad Request",
            HttpHeaders(),
            body.toByteArray(),
            null
        )
        val detailNodeMock = mockk<JsonNode>()
        val rootNodeMock = mockk<JsonNode>()

        every { restClientMock.post() } returns requestBodySpecMock
        every { requestBodySpecMock.uri("/v1/cryptos") } returns requestBodySpecMock
        every { requestBodySpecMock.body(request) } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every { responseMock.toBodilessEntity() } throws httpException
        every { objectMapperMock.readTree(body) } returns rootNodeMock
        every { rootNodeMock.get("detail") } returns detailNodeMock
        every { detailNodeMock.asString() } returns "Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'"

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.saveCrypto(request)
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        assertEquals("Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'", exception.reason)
        verifySequence {
            restClientMock.post()
            requestBodySpecMock.uri("/v1/cryptos")
            requestBodySpecMock.body(request)
            requestBodySpecMock.retrieve()
            responseMock.toBodilessEntity()
            objectMapperMock.readTree(body)
            rootNodeMock.get("detail")
            detailNodeMock.asString()
        }
    }

    @Test
    fun `retrieveCrypto should return null when ld-crypto-service returns 404`() {
        val httpException = HttpClientErrorException.create(
            HttpStatus.NOT_FOUND,
            "Not Found",
            HttpHeaders(),
            """{"detail":"Crypto with id bitcoin does not exists"}""".toByteArray(),
            null
        )

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri("/v1/cryptos/{id}", "bitcoin") } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } throws httpException

        val result = cryptoServiceClient.retrieveCrypto("bitcoin")

        assertThat(result).isNull()
        verifySequence {
            restClientMock.get()
            requestHeadersSpecMock.uri("/v1/cryptos/{id}", "bitcoin")
            requestHeadersSpecMock.retrieve()
            responseMock.body<CryptoResponse>()
        }
    }

    @Test
    fun `retrieveCrypto should rethrow HttpClientErrorException for non-404 errors`() {
        val httpException = HttpClientErrorException.create(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Internal Server Error",
            HttpHeaders(),
            "boom".toByteArray(),
            null
        )

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri("/v1/cryptos/{id}", "bitcoin") } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } throws httpException

        assertThrows<HttpClientErrorException> {
            cryptoServiceClient.retrieveCrypto("bitcoin")
        }
        verifySequence {
            restClientMock.get()
            requestHeadersSpecMock.uri("/v1/cryptos/{id}", "bitcoin")
            requestHeadersSpecMock.retrieve()
            responseMock.body<CryptoResponse>()
        }
    }

    @Test
    fun `retrieveCryptoByIds should return crypto when ld-crypto-service returns 200`() {
        val expectedResponse = cryptoResponseFixture(id = "tether", name = "Tether", symbol = "usdt", price = BigDecimal("1.00"), stablecoin = true)
        val uriFunctionSlot = slot<Function<UriBuilder, URI>>()

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(capture(uriFunctionSlot)) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } returns expectedResponse

        val result = cryptoServiceClient.retrieveCryptoByIds("tether", 825L)
        val builtUri = uriFunctionSlot.captured.apply(UriComponentsBuilder.newInstance())

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(expectedResponse)
        assertThat(builtUri.toString()).isEqualTo("/v1/cryptos/tether/825")
        verifySequence {
            restClientMock.get()
            requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>())
            requestHeadersSpecMock.retrieve()
            responseMock.body<CryptoResponse>()
        }
    }

    @Test
    fun `retrieveCryptoByIds should throw not found response status exception when ld-crypto-service returns 404`() {
        val httpException = HttpClientErrorException.create(
            HttpStatus.NOT_FOUND,
            "Not Found",
            HttpHeaders(),
            """{"detail":"Crypto not found"}""".toByteArray(),
            null
        )
        val uriFunctionSlot = slot<Function<UriBuilder, URI>>()

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(capture(uriFunctionSlot)) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } throws httpException

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.retrieveCryptoByIds("unknown", 999L)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason)
            .isEqualTo("Crypto with coingeckoId 'unknown' and coinMarketCapId '999' not found")
        verifySequence {
            restClientMock.get()
            requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>())
            requestHeadersSpecMock.retrieve()
            responseMock.body<CryptoResponse>()
        }
    }

    @Test
    fun `retrieveCryptoByIds should throw bad gateway response status exception when response body is empty`() {
        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>()) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } returns null

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.retrieveCryptoByIds("bitcoin", 1L)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_GATEWAY)
        assertThat(exception.reason).isEqualTo("Unexpected empty response")
        verifySequence {
            restClientMock.get()
            requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>())
            requestHeadersSpecMock.retrieve()
            responseMock.body<CryptoResponse>()
        }
    }

    @Test
    fun `retrieveCryptoByIds should rethrow HttpClientErrorException for non-404 errors`() {
        val httpException = HttpClientErrorException.create(
            HttpStatus.BAD_GATEWAY,
            "Bad Gateway",
            HttpHeaders(),
            "downstream".toByteArray(),
            null
        )

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>()) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } throws httpException

        assertThrows<HttpClientErrorException> {
            cryptoServiceClient.retrieveCryptoByIds("bitcoin", 1L)
        }
        verifySequence {
            restClientMock.get()
            requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>())
            requestHeadersSpecMock.retrieve()
            responseMock.body<CryptoResponse>()
        }
    }

    @Test
    fun `should return top 24h gainer from ld-crypto-service`() {
        val expectedResponse = cryptoResponseFixture(id = "ethereum", name = "Ethereum", symbol = "eth", price = BigDecimal("3000.00"))
        val uriFunctionSlot = slot<Function<UriBuilder, URI>>()

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(capture(uriFunctionSlot)) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } returns expectedResponse

        val result = cryptoServiceClient.retrieveTop24hGainer(setOf("bitcoin", "ethereum"))
        val builtUri = uriFunctionSlot.captured.apply(UriComponentsBuilder.newInstance())

        assertThat(result)
            .usingRecursiveComparison()
            .isEqualTo(expectedResponse)
        assertThat(builtUri.toString()).isEqualTo("/v1/cryptos/top-gainer-24h?ids=bitcoin,ethereum")
    }

    @Test
    fun `should return null when ids is empty and not call rest client for retrieveTop24hGainer`() {
        val result = cryptoServiceClient.retrieveTop24hGainer(emptySet())

        assertThat(result).isNull()
        verify { restClientMock wasNot Called }
    }

    @Test
    fun `should return null when body is null for retrieveTop24hGainer`() {
        val uriFunctionSlot = slot<Function<UriBuilder, URI>>()

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(capture(uriFunctionSlot)) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<CryptoResponse>() } returns null

        val result = cryptoServiceClient.retrieveTop24hGainer(setOf("bitcoin", "ethereum"))

        assertThat(result).isNull()
    }

    @Test
    fun `should return top performers from ld-crypto-service`() {
        val best = cryptoResponseFixture(id = "solana", name = "Solana", symbol = "sol", price = BigDecimal("142.50"))
        val worst = cryptoResponseFixture(id = "ethereum", name = "Ethereum", symbol = "eth", price = BigDecimal("3120.40"))
        val expected = TopPerformers24hResponse(best, worst)
        val uriFunctionSlot = slot<Function<UriBuilder, URI>>()

        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(capture(uriFunctionSlot)) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<TopPerformers24hResponse>() } returns expected

        val result = cryptoServiceClient.retrieveTopPerformers24h(linkedSetOf("bitcoin", "ethereum"))
        val builtUri = uriFunctionSlot.captured.apply(UriComponentsBuilder.newInstance())

        assertThat(result).isEqualTo(expected)
        assertThat(builtUri.toString())
            .isEqualTo("/v1/cryptos/top-performers-24h?ids=bitcoin,ethereum")
    }

    @Test
    fun `should return null performers for an empty id set without calling downstream`() {
        val result = cryptoServiceClient.retrieveTopPerformers24h(emptySet())

        assertThat(result).isEqualTo(TopPerformers24hResponse(best = null, worst = null))
        verify { restClientMock wasNot Called }
    }

    @Test
    fun `should fail when downstream top performers response body is empty`() {
        every { restClientMock.get() } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.uri(any<Function<UriBuilder, URI>>()) } returns requestHeadersSpecMock
        every { requestHeadersSpecMock.retrieve() } returns responseMock
        every { responseMock.body<TopPerformers24hResponse>() } returns null

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.retrieveTopPerformers24h(setOf("bitcoin"))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_GATEWAY)
    }

    private fun cryptoResponseFixture(
        id: String = "bitcoin",
        name: String = "Bitcoin",
        symbol: String = "btc",
        price: BigDecimal = BigDecimal("50000.00"),
        stablecoin: Boolean = false
    ) = CryptoResponse(
        name = name,
        coingeckoId = id,
        symbol = symbol,
        image = "https://example.com/$id.png",
        price = Price(usd = price, btc = null),
        priceChange = PriceChange(
            changePercentageIn1h = 0.1,
            changePercentageIn24h = 1.5,
            changePercentageIn7d = 5.0,
            changePercentageIn30d = 12.0
        ),
        stablecoin = stablecoin
    )
}
