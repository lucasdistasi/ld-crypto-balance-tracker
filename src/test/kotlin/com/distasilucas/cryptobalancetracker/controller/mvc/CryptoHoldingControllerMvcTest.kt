package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.CryptoHoldingController
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.model.StablecoinHolding
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.service.CryptoHoldingService
import com.ninjasquad.springmockk.MockkBean
import io.mockk.checkUnnecessaryStub
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.UUID

private const val ENDPOINT = "/v1/cryptos/stablecoins"
private const val PLATFORM_ID = "123e4567-e89b-12d3-a456-426614174000"
private const val HOLDING_ID = "223e4567-e89b-12d3-a456-426614174000"

@ExtendWith(SpringExtension::class)
@WebMvcTest(CryptoHoldingController::class)
class CryptoHoldingControllerMvcTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var cryptoHoldingServiceMock: CryptoHoldingService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(cryptoHoldingServiceMock)
        checkUnnecessaryStub(cryptoHoldingServiceMock)
    }

    @Test
    fun `should upsert stablecoin holding and return 201 with body`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "quantity": 100.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "id": "$HOLDING_ID",
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "holding": 100.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val command = UpsertStablecoinHoldingCommand(
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            quantity = BigDecimal("100.0"),
            platformId = UUID.fromString(PLATFORM_ID),
        )
        val holding = StablecoinHolding(
            id = UUID.fromString(HOLDING_ID),
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            holding = BigDecimal("100.0"),
            platformId = UUID.fromString(PLATFORM_ID),
        )

        every { cryptoHoldingServiceMock.upsertStablecoinHolding(command) } returns holding

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isCreated() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
        verify { cryptoHoldingServiceMock.upsertStablecoinHolding(command) }
    }

    @Test
    fun `should return 400 when coinGeckoId is blank`() {
        val payload = """
            {
              "coinGeckoId": " ",
              "coinMarketCapId": 825,
              "quantity": 100.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": ["CoinGecko ID cannot be null or blank"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 when coinGeckoId is null`() {
        val payload = """
            {
              "coinMarketCapId": 825,
              "quantity": 100.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": ["CoinGecko ID cannot be null or blank"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 when coinMarketCapId is null`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": null,
              "quantity": 100.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": ["CoinMarketCap ID cannot be null"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 when coinMarketCapId is zero`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 0,
              "quantity": 100.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": ["CoinMarketCap ID must be a positive number"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 when coinMarketCapId is negative`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": -1,
              "quantity": 100.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": ["CoinMarketCap ID must be a positive number"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 when quantity is null`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": ["Quantity cannot be null"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 when quantity is zero`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "quantity": 0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": ["Quantity must be greater than zero"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 when quantity is negative`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "quantity": -1,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": ["Quantity must be greater than zero"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 when quantity exceeds precision`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "quantity": 1e25,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": ["Quantity must have at most 20 integer digits and 18 fraction digits"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 with all errors sorted when body is empty`() {
        val payload = "{}"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": [
                "CoinGecko ID cannot be null or blank",
                "CoinMarketCap ID cannot be null",
                "Platform ID cannot be null",
                "Quantity cannot be null"
              ]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 with sorted errors when only coinGeckoId and coinMarketCapId are sent`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 825
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": [
                "Platform ID cannot be null",
                "Quantity cannot be null"
              ]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 with sorted errors when only coinGeckoId is sent`() {
        val payload = """
            {
              "coinGeckoId": "tether"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": [
                "CoinMarketCap ID cannot be null",
                "Platform ID cannot be null",
                "Quantity cannot be null"
              ]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 with sorted errors when only quantity is sent`() {
        val payload = """
            {
              "quantity": 100.0
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": [
                "CoinGecko ID cannot be null or blank",
                "CoinMarketCap ID cannot be null",
                "Platform ID cannot be null"
              ]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 when platformId is missing`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "quantity": 100.0
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": ["Platform ID cannot be null"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 400 when crypto is not a stablecoin`() {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "quantity": 1.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val request = StablecoinHoldingRequest(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            quantity = BigDecimal("1.0"),
            platformId = UUID.fromString(PLATFORM_ID),
        )
        val command = request.toCommand()

        every {
            cryptoHoldingServiceMock.upsertStablecoinHolding(command)
        } throws ResponseStatusException(HttpStatus.BAD_REQUEST, "Crypto with coingeckoId 'bitcoin' and coinMarketCapId '1' is not a stablecoin")

        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Crypto with coingeckoId 'bitcoin' and coinMarketCapId '1' is not a stablecoin",
              "instance": "$ENDPOINT",
              "errors": ["Crypto with coingeckoId 'bitcoin' and coinMarketCapId '1' is not a stablecoin"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
        verify { cryptoHoldingServiceMock.upsertStablecoinHolding(command) }
    }

    @Test
    fun `should return 400 when saveCrypto propagates symbol mismatch`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "quantity": 100.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val request = StablecoinHoldingRequest(
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            quantity = BigDecimal("100.0"),
            platformId = UUID.fromString(PLATFORM_ID),
        )
        val command = request.toCommand()

        every {
            cryptoHoldingServiceMock.upsertStablecoinHolding(command)
        } throws ResponseStatusException(HttpStatus.BAD_REQUEST, "Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'")

        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'",
              "instance": "$ENDPOINT",
              "errors": ["Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
        verify { cryptoHoldingServiceMock.upsertStablecoinHolding(command) }
    }

    @Test
    fun `should return 404 when platform is not found`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "quantity": 100.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val request = StablecoinHoldingRequest(
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            quantity = BigDecimal("100.0"),
            platformId = UUID.fromString(PLATFORM_ID),
        )
        val command = request.toCommand()

        every {
            cryptoHoldingServiceMock.upsertStablecoinHolding(command)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $PLATFORM_ID not found")

        val expectedJson = """
            {
              "title": "Not Found",
              "status": 404,
              "detail": "Platform with id $PLATFORM_ID not found",
              "instance": "$ENDPOINT",
              "errors": ["Platform with id $PLATFORM_ID not found"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isNotFound() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
        verify { cryptoHoldingServiceMock.upsertStablecoinHolding(command) }
    }

    @Test
    fun `should return 404 when crypto is not found downstream`() {
        val payload = """
            {
              "coinGeckoId": "unknown",
              "coinMarketCapId": 999,
              "quantity": 1.0,
              "platformId": "$PLATFORM_ID"
            }
        """
        val request = StablecoinHoldingRequest(
            coinGeckoId = "unknown",
            coinMarketCapId = 999L,
            quantity = BigDecimal("1.0"),
            platformId = UUID.fromString(PLATFORM_ID),
        )
        val command = request.toCommand()

        every {
            cryptoHoldingServiceMock.upsertStablecoinHolding(command)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Crypto with coingeckoId 'unknown' and coinMarketCapId '999' not found")

        val expectedJson = """
            {
              "title": "Not Found",
              "status": 404,
              "detail": "Crypto with coingeckoId 'unknown' and coinMarketCapId '999' not found",
              "instance": "$ENDPOINT",
              "errors": ["Crypto with coingeckoId 'unknown' and coinMarketCapId '999' not found"]
            }
        """

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isNotFound() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
        verify { cryptoHoldingServiceMock.upsertStablecoinHolding(command) }
    }
}
