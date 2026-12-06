package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.CryptoPriceTargetController
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTarget
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTargetCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.service.CryptoPriceTargetService
import com.ninjasquad.springmockk.MockkBean
import io.mockk.checkUnnecessaryStub
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.math.BigDecimal
import java.util.UUID

private const val ENDPOINT = "/v1/price-targets"
private const val PRICE_TARGET_ID = "8c2c82e3-1d07-4d6c-bd78-071e265c5c3c"

@ExtendWith(SpringExtension::class)
@WebMvcTest(CryptoPriceTargetController::class)
class CryptoPriceTargetControllerMvcTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var cryptoPriceTargetServiceMock: CryptoPriceTargetService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(cryptoPriceTargetServiceMock)
        checkUnnecessaryStub(cryptoPriceTargetServiceMock)
    }

    @Test
    fun `should create price target and return response with 201`() {
        val command = CreateCryptoPriceTargetCommand("bitcoin", 1L, BigDecimal("100000.00"))
        val target = CryptoPriceTarget(
            id = UUID.fromString(PRICE_TARGET_ID),
            crypto = CryptoPriceTargetCrypto(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetPrice = BigDecimal("100000.00"),
            currentPriceUsd = BigDecimal("95000"),
            changeToTargetUsd = BigDecimal("5000.00"),
            changeToTargetPercentage = 5.26,
            usdPriceAvailable = true,
        )
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetPrice": "100000.00"
            }
        """
        val expectedJson = """
            {
              "id": "$PRICE_TARGET_ID",
              "crypto": {
                "coinGeckoId": "bitcoin",
                "coinMarketCapId": 1,
                "name": "Bitcoin",
                "symbol": "BTC",
                "image": "https://example.com/bitcoin.png",
                "price": {
                  "usd": "95000"
                }
              },
              "targetPrice": {
                "usd": "100000"
              },
              "changeToTarget": {
                "usd": "5000",
                "percentage": 5.26
              }
            }
        """

        every { cryptoPriceTargetServiceMock.savePriceTarget(command) } returns target

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isCreated() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoPriceTargetServiceMock.savePriceTarget(command) }
    }

    @Test
    fun `should return unavailable valuation without failing to create target`() {
        val command = CreateCryptoPriceTargetCommand("bitcoin", 1L, BigDecimal("100000"))
        val target = CryptoPriceTarget(
            id = UUID.fromString(PRICE_TARGET_ID),
            crypto = CryptoPriceTargetCrypto(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetPrice = BigDecimal("100000"),
            currentPriceUsd = null,
            changeToTargetUsd = null,
            changeToTargetPercentage = null,
            usdPriceAvailable = false,
        )
        val expectedJson = """
            {
              "id": "$PRICE_TARGET_ID",
              "crypto": {
                "coinGeckoId": "bitcoin",
                "coinMarketCapId": 1,
                "name": "Bitcoin",
                "symbol": "BTC",
                "image": "https://example.com/bitcoin.png",
                "price": {
                  "usd": null
                },
                "valuationStatus": "UNAVAILABLE"
              },
              "targetPrice": {
                "usd": "100000"
              },
              "changeToTarget": {
                "usd": null,
                "percentage": null
              }
            }
        """

        every { cryptoPriceTargetServiceMock.savePriceTarget(command) } returns target

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = """
                {
                  "coinGeckoId": "bitcoin",
                  "coinMarketCapId": 1,
                  "targetPrice": "100000"
                }
            """
        }.andExpect {
            status { isCreated() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoPriceTargetServiceMock.savePriceTarget(command) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1"])
    fun `should reject non-positive target prices`(targetPrice: String) {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetPrice": "$targetPrice"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target price must be greater than zero"]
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
    fun `should require target price to be sent as a JSON string`() {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetPrice": 100000
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Decimal value must be provided as a JSON string",
              "errors": ["Decimal value must be provided as a JSON string"]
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
    fun `should reject target price with more than 18 fraction digits`() {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetPrice": "0.0000000000000000001"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target price must have at most 20 integer digits and 18 fraction digits"]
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
}
