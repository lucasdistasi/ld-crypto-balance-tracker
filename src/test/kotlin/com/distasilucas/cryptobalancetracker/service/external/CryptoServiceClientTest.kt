package com.distasilucas.cryptobalancetracker.service.external

import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoRequest
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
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
import java.net.URI
import java.util.function.Function

class CryptoServiceClientTest {

    private val restClientMock = mockk<RestClient>()
    private val requestHeadersSpecMock = mockk<RestClient.RequestHeadersUriSpec<*>>()
    private val requestBodySpecMock = mockk<RestClient.RequestBodyUriSpec>()
    private val responseMock = mockk<RestClient.ResponseSpec>()
    private val objectMapper = mockk<ObjectMapper>()
    private val cryptoServiceClient = CryptoServiceClient(restClientMock, objectMapper)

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
    }

    @Test
    fun `should return cryptos from ld-crypto-service for ids`() {
        val expectedResponse = listOf(
            cryptoResponseFixture(id = "bitcoin", name = "Bitcoin", symbol = "btc"),
            cryptoResponseFixture(id = "ethereum", name = "Ethereum", symbol = "eth", price = "3000.00")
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
        val detailNode = mockk<JsonNode>()
        val rootNode = mockk<JsonNode>()

        every { restClientMock.post() } returns requestBodySpecMock
        every { requestBodySpecMock.uri("/v1/cryptos") } returns requestBodySpecMock
        every { requestBodySpecMock.body(request) } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every { responseMock.toBodilessEntity() } throws httpException
        every { objectMapper.readTree(body) } returns rootNode
        every { rootNode.get("detail") } returns detailNode
        every { detailNode.asString() } returns "coingeckoId: 'bitcoin' not found"

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.saveCrypto(request)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
        assertEquals("coingeckoId: 'bitcoin' not found", exception.reason)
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
        val rootNode = mockk<JsonNode>()

        every { restClientMock.post() } returns requestBodySpecMock
        every { requestBodySpecMock.uri("/v1/cryptos") } returns requestBodySpecMock
        every { requestBodySpecMock.body(request) } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every { responseMock.toBodilessEntity() } throws httpException
        every { objectMapper.readTree(body) } returns rootNode
        every { rootNode.get("detail") } returns null

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.saveCrypto(request)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
        assertEquals("Not Found", exception.reason)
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
        every { objectMapper.readTree(body) } throws RuntimeException("Invalid JSON")

        val exception = assertThrows<ResponseStatusException> {
            cryptoServiceClient.saveCrypto(request)
        }

        assertEquals(HttpStatus.NOT_FOUND, exception.statusCode)
        assertEquals("Not Found", exception.reason)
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

        val exception = assertThrows<HttpClientErrorException> {
            cryptoServiceClient.saveCrypto(request)
        }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
    }

    @Test
    fun `should return top 24h gainer from ld-crypto-service`() {
        val expectedResponse = cryptoResponseFixture(id = "ethereum", name = "Ethereum", symbol = "eth", price = "3000.00")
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

    private fun cryptoResponseFixture(
        id: String = "bitcoin",
        name: String = "Bitcoin",
        symbol: String = "btc",
        price: String = "50000.00",
        isStablecoin: Boolean = false
    ) = CryptoResponse(
        name = name,
        coingeckoId = id,
        symbol = symbol,
        image = "https://example.com/$id.png",
        price = price,
        priceChange = PriceChange(
            changePercentageIn1h = 0.1,
            changePercentageIn24h = 1.5,
            changePercentageIn7d = 5.0,
            changePercentageIn30d = 12.0
        ),
        isStablecoin = isStablecoin
    )
}
