package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.CryptoGoalController
import com.distasilucas.cryptobalancetracker.model.CryptoGoal
import com.distasilucas.cryptobalancetracker.model.CryptoGoalCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalValueResponse
import com.distasilucas.cryptobalancetracker.model.response.PageCryptoGoalResponse
import com.distasilucas.cryptobalancetracker.service.CryptoGoalService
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
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import java.math.BigDecimal
import java.util.UUID

private const val ENDPOINT = "/v1/goals"
private const val GOAL_ID = "8c2c82e3-1d07-4d6c-bd78-071e265c5c3c"

@ExtendWith(SpringExtension::class)
@WebMvcTest(CryptoGoalController::class)
class CryptoGoalControllerMvcTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var cryptoGoalServiceMock: CryptoGoalService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(cryptoGoalServiceMock)
        checkUnnecessaryStub(cryptoGoalServiceMock)
    }

    @Test
    fun `should create goal and return response with 201`() {
        val command = CreateCryptoGoalCommand("bitcoin", 1L, BigDecimal.ONE)
        val goal = CryptoGoal(
            id = UUID.fromString(GOAL_ID),
            crypto = CryptoGoalCrypto(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetQuantity = BigDecimal.ONE,
            currentQuantity = BigDecimal("0.5"),
            completionPercentage = 50.0,
            remainingQuantity = BigDecimal("0.5"),
            remainingValueUsd = BigDecimal("25000.00"),
            usdPriceAvailable = true,
        )
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetQuantity": "1"
            }
        """
        val expectedJson = """
            {
              "id": "$GOAL_ID",
              "crypto": {
                "coinGeckoId": "bitcoin",
                "coinMarketCapId": 1,
                "name": "Bitcoin",
                "symbol": "BTC",
                "image": "https://example.com/bitcoin.png"
              },
              "targetQuantity": "1",
              "currentQuantity": "0.5",
              "completionPercentage": 50.0,
              "remainingQuantity": "0.5",
              "remainingValue": {
                "usd": "25000"
              }
            }
        """

        every { cryptoGoalServiceMock.saveGoal(command) } returns goal

        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isCreated() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoGoalServiceMock.saveGoal(command) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1"])
    fun `should reject non-positive CoinMarketCap IDs`(coinMarketCapId: String) {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": $coinMarketCapId,
              "targetQuantity": "1"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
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
    fun `should reject CoinMarketCap ID greater than Long max value`() {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 9223372036854775808,
              "targetQuantity": "1"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Malformed JSON syntax",
              "errors": ["Malformed JSON syntax"]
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
    fun `should reject fractional CoinMarketCap IDs`() {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1.5,
              "targetQuantity": "1"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Value must be provided as a JSON integer",
              "errors": ["Value must be provided as a JSON integer"]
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
    fun `should require target quantity to be sent as a JSON string`() {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetQuantity": 0.33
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

    @ParameterizedTest
    @ValueSource(strings = ["0", "-0.1"])
    fun `should reject non-positive target quantities`(targetQuantity: String) {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetQuantity": "$targetQuantity"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target quantity must be greater than zero"]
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
    fun `should reject target quantity that is not a decimal string`() {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetQuantity": "not-a-number"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target quantity must be a valid decimal string"]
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
    fun `should reject target quantity with more than 18 fraction digits`() {
        val payload = """
            {
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "targetQuantity": "0.0000000000000000001"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target quantity must have at most 20 integer digits and 18 fraction digits"]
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
    fun `should update goal target and return recalculated goal with 200`() {
        val command = UpdateCryptoGoalCommand(BigDecimal("1.5"))
        val goal = CryptoGoal(
            id = UUID.fromString(GOAL_ID),
            crypto = CryptoGoalCrypto(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetQuantity = BigDecimal("1.5"),
            currentQuantity = BigDecimal("0.5"),
            completionPercentage = 33.33,
            remainingQuantity = BigDecimal.ONE,
            remainingValueUsd = BigDecimal("50000.00"),
            usdPriceAvailable = true,
        )
        val payload = """{"targetQuantity":"1.5"}"""
        val expectedJson = """
            {
              "id": "$GOAL_ID",
              "crypto": {
                "coinGeckoId": "bitcoin",
                "coinMarketCapId": 1,
                "name": "Bitcoin",
                "symbol": "BTC",
                "image": "https://example.com/bitcoin.png"
              },
              "targetQuantity": "1.5",
              "currentQuantity": "0.5",
              "completionPercentage": 33.33,
              "remainingQuantity": "1",
              "remainingValue": {
                "usd": "50000"
              }
            }
        """

        every { cryptoGoalServiceMock.updateGoal(UUID.fromString(GOAL_ID), command) } returns goal

        mockMvc.patch("$ENDPOINT/$GOAL_ID") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoGoalServiceMock.updateGoal(UUID.fromString(GOAL_ID), command) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1"])
    fun `should reject non-positive target quantity when updating goal`(targetQuantity: String) {
        val payload = """{"targetQuantity":"$targetQuantity"}"""
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target quantity must be greater than zero"]
            }
        """

        mockMvc.patch("$ENDPOINT/$GOAL_ID") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should require target quantity when updating goal`() {
        val payload = """{}"""
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Target quantity cannot be null"]
            }
        """

        mockMvc.patch("$ENDPOINT/$GOAL_ID") {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should delete goal and return no content`() {
        every { cryptoGoalServiceMock.deleteGoal(UUID.fromString(GOAL_ID)) } returns Unit

        mockMvc.delete("$ENDPOINT/$GOAL_ID").andExpect {
            status { isNoContent() }
            content { string("") }
        }

        verify(exactly = 1) { cryptoGoalServiceMock.deleteGoal(UUID.fromString(GOAL_ID)) }
    }

    @Test
    fun `should return bad request when deleting goal with malformed UUID`() {
        val invalidId = "not-a-uuid"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Invalid value $invalidId for goalId",
              "errors": ["Invalid value $invalidId for goalId"]
            }
        """

        mockMvc.delete("$ENDPOINT/$invalidId").andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return paginated goals with defaults and full goal responses`() {
        val pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "coinGeckoId"))
        val goalResponse = CryptoGoalResponse(
            id = UUID.fromString(GOAL_ID),
            crypto = CryptoGoalCryptoResponse(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetQuantity = BigDecimal("1.5"),
            currentQuantity = BigDecimal("0.5"),
            completionPercentage = 33.33,
            remainingQuantity = BigDecimal.ONE,
            remainingValue = CryptoGoalValueResponse(BigDecimal("50000")),
        )
        val response = PageCryptoGoalResponse(
            page = 0,
            totalPages = 2,
            totalElements = 11,
            currentPageSize = 1,
            hasNextPage = true,
            hasPreviousPage = false,
            content = listOf(goalResponse),
        )
        val expectedJson = """
            {
              "page": 0,
              "totalPages": 2,
              "totalElements": 11,
              "currentPageSize": 1,
              "hasNextPage": true,
              "hasPreviousPage": false,
              "content": [
                {
                  "id": "$GOAL_ID",
                  "crypto": {
                    "coinGeckoId": "bitcoin",
                    "coinMarketCapId": 1,
                    "name": "Bitcoin",
                    "symbol": "BTC",
                    "image": "https://example.com/bitcoin.png"
                  },
                  "targetQuantity": "1.5",
                  "currentQuantity": "0.5",
                  "completionPercentage": 33.33,
                  "remainingQuantity": "1",
                  "remainingValue": {
                    "usd": "50000"
                  }
                }
              ]
            }
        """

        every { cryptoGoalServiceMock.getGoals(pageable) } returns response

        mockMvc.get(ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoGoalServiceMock.getGoals(pageable) }
    }

    @Test
    fun `should return an empty paginated response with 200`() {
        val pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "coinGeckoId"))
        val response = PageCryptoGoalResponse(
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
        every { cryptoGoalServiceMock.getGoals(pageable) } returns response

        mockMvc.get(ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoGoalServiceMock.getGoals(pageable) }
    }

    @Test
    fun `should retrieve a single goal by ID with 200`() {
        val goalId = UUID.fromString(GOAL_ID)
        val goal = CryptoGoal(
            id = goalId,
            crypto = CryptoGoalCrypto(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                name = "Bitcoin",
                symbol = "BTC",
                image = "https://example.com/bitcoin.png",
            ),
            targetQuantity = BigDecimal("1.5"),
            currentQuantity = BigDecimal("0.5"),
            completionPercentage = 33.33,
            remainingQuantity = BigDecimal.ONE,
            remainingValueUsd = BigDecimal("50000.00"),
            usdPriceAvailable = true,
        )
        val expectedJson = """
            {
              "id": "$GOAL_ID",
              "crypto": {
                "coinGeckoId": "bitcoin",
                "coinMarketCapId": 1,
                "name": "Bitcoin",
                "symbol": "BTC",
                "image": "https://example.com/bitcoin.png"
              },
              "targetQuantity": "1.5",
              "currentQuantity": "0.5",
              "completionPercentage": 33.33,
              "remainingQuantity": "1",
              "remainingValue": {
                "usd": "50000"
              }
            }
        """

        every { cryptoGoalServiceMock.getGoalById(goalId) } returns goal

        mockMvc.get("$ENDPOINT/$GOAL_ID").andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoGoalServiceMock.getGoalById(goalId) }
    }

    @Test
    fun `should return bad request when retrieving goal with malformed UUID`() {
        val invalidId = "not-a-uuid"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Invalid value $invalidId for goalId",
              "errors": ["Invalid value $invalidId for goalId"]
            }
        """

        mockMvc.get("$ENDPOINT/$invalidId").andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should reject a negative goal page`() {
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
    fun `should reject goal page sizes outside the allowed range`(size: Int) {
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
}
