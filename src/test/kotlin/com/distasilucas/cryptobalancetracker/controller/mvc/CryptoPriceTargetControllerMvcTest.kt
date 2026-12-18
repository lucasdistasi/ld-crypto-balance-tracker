package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.CryptoPriceTargetController
import com.distasilucas.cryptobalancetracker.mapper.toResponse
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTarget
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTargetCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.response.PageCryptoPriceTargetResponse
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
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import org.springframework.web.server.ResponseStatusException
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
    fun `should retrieve a page of price targets with requested pagination and ordering`() {
        val pageable = PageRequest.of(
            1,
            5,
            Sort.by(Sort.Direction.ASC, "coinGeckoId", "targetPrice"),
        )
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
            currentPriceUsd = BigDecimal("95000"),
            currentPriceBtc = BigDecimal.ONE,
            changeToTargetUsd = BigDecimal("5000"),
            changeToTargetPercentage = 5.26,
            usdPriceAvailable = true,
        )
        val response = PageCryptoPriceTargetResponse(
            page = 1,
            totalPages = 2,
            totalElements = 6,
            currentPageSize = 1,
            hasNextPage = true,
            hasPreviousPage = true,
            content = listOf(target.toResponse()),
        )
        val expectedJson = """
            {
              "page": 1,
              "totalPages": 2,
              "totalElements": 6,
              "currentPageSize": 1,
              "hasNextPage": true,
              "hasPreviousPage": true,
              "content": [
                {
                  "id": "$PRICE_TARGET_ID",
                  "crypto": {
                    "coinGeckoId": "bitcoin",
                    "coinMarketCapId": 1,
                    "name": "Bitcoin",
                    "symbol": "BTC",
                    "image": "https://example.com/bitcoin.png",
                    "price": {
                      "usd": "95000",
                      "btc": "1"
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
              ]
            }
        """

        every { cryptoPriceTargetServiceMock.getPriceTargets(pageable) } returns response

        mockMvc.get(ENDPOINT) {
            param("page", "1")
            param("size", "5")
        }.andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoPriceTargetServiceMock.getPriceTargets(pageable) }
    }

    @Test
    fun `should use default pagination parameters and return an empty page`() {
        val pageable = PageRequest.of(
            0,
            10,
            Sort.by(Sort.Direction.ASC, "coinGeckoId", "targetPrice"),
        )
        val response = PageCryptoPriceTargetResponse(
            page = 0,
            totalPages = 0,
            totalElements = 0,
            currentPageSize = 0,
            hasNextPage = false,
            hasPreviousPage = false,
            content = emptyList(),
        )
        val expectedJson = """
            {
              "page": 0,
              "totalPages": 0,
              "totalElements": 0,
              "currentPageSize": 0,
              "hasNextPage": false,
              "hasPreviousPage": false,
              "content": []
            }
        """

        every { cryptoPriceTargetServiceMock.getPriceTargets(pageable) } returns response

        mockMvc.get(ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoPriceTargetServiceMock.getPriceTargets(pageable) }
    }

    @Test
    fun `should reject a negative price target page`() {
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Page must be greater than or equal to zero",
              "errors": ["Page must be greater than or equal to zero"]
            }
        """

        mockMvc.get(ENDPOINT) {
            param("page", "-1")
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = [4, 101])
    fun `should reject price target page sizes outside the allowed range`(size: Int) {
        val validationMessage = if (size < 5) {
            "Page size must be at least 5"
        } else {
            "Page size must not exceed 100"
        }
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$validationMessage",
              "errors": ["$validationMessage"]
            }
        """

        mockMvc.get(ENDPOINT) {
            param("size", size.toString())
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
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
                  "usd": "95000",
                  "btc": null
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
    fun `should retrieve price target and return the full response`() {
        val targetId = UUID.fromString(PRICE_TARGET_ID)
        val target = CryptoPriceTarget(
            id = targetId,
            crypto = CryptoPriceTargetCrypto(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetPrice = BigDecimal("100000"),
            currentPriceUsd = BigDecimal("95000"),
            changeToTargetUsd = BigDecimal("5000"),
            changeToTargetPercentage = 5.26,
            usdPriceAvailable = true,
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
                  "usd": "95000",
                  "btc": null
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

        every { cryptoPriceTargetServiceMock.getPriceTargetById(targetId) } returns target

        mockMvc.get("$ENDPOINT/$PRICE_TARGET_ID").andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoPriceTargetServiceMock.getPriceTargetById(targetId) }
    }

    @Test
    fun `should return not found when retrieving an unknown price target`() {
        val targetId = UUID.fromString(PRICE_TARGET_ID)
        val reason = "Crypto price target with id $targetId not found"
        val expectedJson = """
            {
              "title": "Not Found",
              "status": 404,
              "detail": "$reason",
              "errors": ["$reason"]
            }
        """

        every {
            cryptoPriceTargetServiceMock.getPriceTargetById(targetId)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, reason)

        mockMvc.get("$ENDPOINT/$PRICE_TARGET_ID").andExpect {
            status { isNotFound() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoPriceTargetServiceMock.getPriceTargetById(targetId) }
    }

    @Test
    fun `should return bad request when retrieving with malformed price target UUID`() {
        val invalidId = "not-a-uuid"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Invalid value $invalidId for priceTargetId",
              "errors": ["Invalid value $invalidId for priceTargetId"]
            }
        """

        mockMvc.get("$ENDPOINT/$invalidId").andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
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
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetPrice": "100000"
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
                  "usd": null,
                  "btc": null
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
            content = payload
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
    fun `should reject non-numeric target price text`() {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetPrice": "not-a-number"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target price must be a valid decimal string"]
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

    @Test
    fun `should update target price and return the full response`() {
        val targetId = UUID.fromString(PRICE_TARGET_ID)
        val command = UpdateCryptoPriceTargetCommand(BigDecimal("120000.00"))
        val target = CryptoPriceTarget(
            id = targetId,
            crypto = CryptoPriceTargetCrypto(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetPrice = BigDecimal("120000.00"),
            currentPriceUsd = BigDecimal("95000"),
            changeToTargetUsd = BigDecimal("25000"),
            changeToTargetPercentage = 26.32,
            usdPriceAvailable = true,
        )
        val payload = """{"targetPrice":"120000.00"}"""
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
                  "usd": "95000",
                  "btc": null
                }
              },
              "targetPrice": {
                "usd": "120000"
              },
              "changeToTarget": {
                "usd": "25000",
                "percentage": 26.32
              }
            }
        """

        every { cryptoPriceTargetServiceMock.updatePriceTarget(targetId, command) } returns target

        mockMvc.patch("$ENDPOINT/$PRICE_TARGET_ID") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoPriceTargetServiceMock.updatePriceTarget(targetId, command) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1"])
    fun `should reject non-positive target prices when updating`(targetPrice: String) {
        val payload = """{"targetPrice":"$targetPrice"}"""
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target price must be greater than zero"]
            }
        """

        mockMvc.patch("$ENDPOINT/$PRICE_TARGET_ID") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should reject non-numeric target price text when updating`() {
        val payload = """{"targetPrice":"not-a-number"}"""
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target price must be a valid decimal string"]
            }
        """

        mockMvc.patch("$ENDPOINT/$PRICE_TARGET_ID") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should require target price when updating`() {
        val payload = "{}"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target price cannot be null"]
            }
        """

        mockMvc.patch("$ENDPOINT/$PRICE_TARGET_ID") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should require target price to be sent as a JSON string when updating`() {
        val payload = """{"targetPrice":120000}"""
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Decimal value must be provided as a JSON string",
              "errors": ["Decimal value must be provided as a JSON string"]
            }
        """

        mockMvc.patch("$ENDPOINT/$PRICE_TARGET_ID") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should reject malformed price target UUID when updating`() {
        val invalidId = "not-a-uuid"
        val payload = """{"targetPrice":"120000"}"""
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Invalid value $invalidId for priceTargetId",
              "errors": ["Invalid value $invalidId for priceTargetId"]
            }
        """

        mockMvc.patch("$ENDPOINT/$invalidId") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return conflict when requested price already belongs to another target for the crypto`() {
        val targetId = UUID.fromString(PRICE_TARGET_ID)
        val reason = "A price target already exists for crypto 'bitcoin' at the requested price"
        val payload = """{"targetPrice":"120000"}"""
        every {
            cryptoPriceTargetServiceMock.updatePriceTarget(
                targetId,
                UpdateCryptoPriceTargetCommand(BigDecimal("120000")),
            )
        } throws ResponseStatusException(HttpStatus.CONFLICT, reason)

        mockMvc.patch("$ENDPOINT/$PRICE_TARGET_ID") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isConflict() }
            content {
                json(
                    """
                        {
                          "title": "Conflict",
                          "status": 409,
                          "detail": "$reason",
                          "errors": ["$reason"]
                        }
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }

        verify(exactly = 1) {
            cryptoPriceTargetServiceMock.updatePriceTarget(
                targetId,
                UpdateCryptoPriceTargetCommand(BigDecimal("120000")),
            )
        }
    }

    @Test
    fun `should return not found when updating an unknown price target`() {
        val targetId = UUID.fromString(PRICE_TARGET_ID)
        val reason = "Crypto price target with id $targetId not found"
        val payload = """{"targetPrice":"120000"}"""

        every {
            cryptoPriceTargetServiceMock.updatePriceTarget(
                targetId,
                UpdateCryptoPriceTargetCommand(BigDecimal("120000")),
            )
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, reason)

        mockMvc.patch("$ENDPOINT/$PRICE_TARGET_ID") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isNotFound() }
            content {
                json(
                    """
                        {
                          "title": "Not Found",
                          "status": 404,
                          "detail": "$reason",
                          "errors": ["$reason"]
                        }
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }

        verify(exactly = 1) {
            cryptoPriceTargetServiceMock.updatePriceTarget(
                targetId,
                UpdateCryptoPriceTargetCommand(BigDecimal("120000")),
            )
        }
    }

    @Test
    fun `should delete price target and return no content`() {
        val targetId = UUID.fromString(PRICE_TARGET_ID)

        every { cryptoPriceTargetServiceMock.deletePriceTarget(targetId) } returns Unit

        mockMvc.delete("$ENDPOINT/$PRICE_TARGET_ID").andExpect {
            status { isNoContent() }
            content { string("") }
        }

        verify(exactly = 1) { cryptoPriceTargetServiceMock.deletePriceTarget(targetId) }
    }

    @Test
    fun `should return bad request when deleting price target with malformed UUID`() {
        val invalidId = "not-a-uuid"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Invalid value $invalidId for priceTargetId",
              "errors": ["Invalid value $invalidId for priceTargetId"]
            }
        """

        mockMvc.delete("$ENDPOINT/$invalidId").andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }
}
