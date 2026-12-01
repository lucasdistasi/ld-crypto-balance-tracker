package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.CryptoTransactionController
import com.distasilucas.cryptobalancetracker.model.TransactionType
import com.distasilucas.cryptobalancetracker.model.command.CryptoReference
import com.distasilucas.cryptobalancetracker.model.command.RecordCryptoTransactionCommand
import com.distasilucas.cryptobalancetracker.service.CryptoTransactionService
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
import java.time.LocalDateTime
import java.util.*

private const val ENDPOINT = "/v1/cryptos/transactions"
private const val PLATFORM_ID = "123e4567-e89b-12d3-a456-426614174000"
private const val IDEMPOTENCY_KEY = "mvc-test-key"
private const val VALID_TRANSACTION_PAYLOAD = """
    {
      "platformId": "$PLATFORM_ID",
      "side": "BUY",
      "occurredAt": "2025-10-14T12:00:00",
      "baseAsset": {
        "coingeckoId": "bitcoin",
        "coinMarketCapId": 1
      },
      "quoteAsset": {
        "coingeckoId": "tether",
        "coinMarketCapId": 825
      },
      "baseQuantity": "0.5",
      "quoteAmount": "25000",
      "unitPrice": "50000"
    }
"""
private const val VALID_TRANSACTION_PAYLOAD_WITH_FEE = """
    {
      "platformId": "$PLATFORM_ID",
      "side": "BUY",
      "occurredAt": "2025-10-14T12:00:00",
      "baseAsset": {
        "coingeckoId": "bitcoin",
        "coinMarketCapId": 1
      },
      "quoteAsset": {
        "coingeckoId": "tether",
        "coinMarketCapId": 825
      },
      "baseQuantity": "0.5",
      "quoteAmount": "25000",
      "unitPrice": "50000",
      "fee": {
        "amount": "0.01",
        "asset": {
          "coingeckoId": "bitcoin",
          "coinMarketCapId": 1
        },
        "deductedFromReceivedAmount": true
      }
    }
"""

@ExtendWith(SpringExtension::class)
@WebMvcTest(CryptoTransactionController::class)
class CryptoTransactionControllerMvcTest(
    @param:Autowired private val mockMvc: MockMvc
) {

    @MockkBean
    private lateinit var cryptoTransactionServiceMock: CryptoTransactionService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(cryptoTransactionServiceMock)
        checkUnnecessaryStub(cryptoTransactionServiceMock)
    }

    @Test
    fun `should return 201 when request is valid`() {
        val command = RecordCryptoTransactionCommand(
            idempotencyKey = IDEMPOTENCY_KEY,
            crypto = CryptoReference("bitcoin", 1L),
            stablecoin = CryptoReference("tether", 825L),
            baseQuantity = BigDecimal("0.5"),
            quoteAmount = BigDecimal("25000"),
            unitPrice = BigDecimal("50000"),
            platformId = UUID.fromString(PLATFORM_ID),
            occurredAt = LocalDateTime.of(2025, 10, 14, 12, 0),
            side = TransactionType.BUY,
            fee = null,
        )

        every { cryptoTransactionServiceMock.makeCEXTransaction(command) } returns Unit

        mockMvc.post(ENDPOINT) {
            header("Idempotency-Key", IDEMPOTENCY_KEY)
            contentType = APPLICATION_JSON
            content = VALID_TRANSACTION_PAYLOAD
        }.andExpect {
            status { isCreated() }
            content { string("") }
        }

        verify(exactly = 1) { cryptoTransactionServiceMock.makeCEXTransaction(command) }
    }

    @Test
    fun `should return 400 when base asset is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "baseAsset": {"coingeckoId": "bitcoin", "coinMarketCapId": 1}
                """ to """
                    "baseAsset": null
                """,
            ),
            expectedErrors = listOf("Base asset cannot be null"),
        )
    }

    @Test
    fun `should return 400 when base asset CoinGecko ID is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coingeckoId": "bitcoin"
                """ to """
                    "coingeckoId": null
                """,
            ),
            expectedErrors = listOf("CoinGecko ID cannot be null or blank"),
        )
    }

    @Test
    fun `should return 400 when base asset CoinGecko ID is blank`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coingeckoId": "bitcoin"
                """ to """
                    "coingeckoId": " "
                """,
            ),
            expectedErrors = listOf("CoinGecko ID cannot be null or blank"),
        )
    }

    @Test
    fun `should return 400 when base asset CoinGecko ID is too long`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coingeckoId": "bitcoin"
                """ to """
                    "coingeckoId": "${"x".repeat(256)}"
                """,
            ),
            expectedErrors = listOf("CoinGecko ID must be at most 255 characters"),
        )
    }

    @Test
    fun `should return 400 when base asset CoinMarketCap ID is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coinMarketCapId": 1
                """ to """
                    "coinMarketCapId": null
                """,
            ),
            expectedErrors = listOf("CoinMarketCap ID cannot be null"),
        )
    }

    @Test
    fun `should return 400 when base asset CoinMarketCap ID is zero`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coinMarketCapId": 1
                """ to """
                    "coinMarketCapId": 0
                """,
            ),
            expectedErrors = listOf("CoinMarketCap ID must be a positive number"),
        )
    }

    @Test
    fun `should return 400 when base asset CoinMarketCap ID is negative`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coinMarketCapId": 1
                """ to """
                    "coinMarketCapId": -1
                """,
            ),
            expectedErrors = listOf("CoinMarketCap ID must be a positive number"),
        )
    }

    @Test
    fun `should return 400 when base quantity is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "baseQuantity": "0.5"
                """ to """
                    "baseQuantity": null
                """,
            ),
            expectedErrors = listOf("Base quantity cannot be null"),
        )
    }

    @Test
    fun `should return 400 when base quantity is zero`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "baseQuantity": "0.5"
                """ to """
                    "baseQuantity": "0"
                """,
            ),
            expectedErrors = listOf("Base quantity must be greater than zero"),
        )
    }

    @Test
    fun `should return 400 when base quantity is negative`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "baseQuantity": "0.5"
                """ to """
                    "baseQuantity": "-1"
                """,
            ),
            expectedErrors = listOf("Base quantity must be greater than zero"),
        )
    }

    @Test
    fun `should return 400 when base quantity has too many integer digits`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "baseQuantity": "0.5"
                """ to """
                    "baseQuantity": "${"1".repeat(21)}"
                """,
            ),
            expectedErrors = listOf("Base quantity must have at most 20 integer digits and 18 fraction digits"),
        )
    }

    @Test
    fun `should return 400 when base quantity has too many fraction digits`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "baseQuantity": "0.5"
                """ to """
                    "baseQuantity": "0.1234567890123456789"
                """,
            ),
            expectedErrors = listOf("Base quantity must have at most 20 integer digits and 18 fraction digits"),
        )
    }

    @Test
    fun `should return 400 when platform ID is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "platformId": "$PLATFORM_ID"
                """ to """
                    "platformId": null
                """,
            ),
            expectedErrors = listOf("Platform ID cannot be null"),
        )
    }

    @Test
    fun `should return 400 when quote amount is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "quoteAmount": "25000"
                """ to """
                    "quoteAmount": null
                """,
            ),
            expectedErrors = listOf("Quote amount cannot be null"),
        )
    }

    @Test
    fun `should return 400 when quote amount is zero`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "quoteAmount": "25000"
                """ to """
                    "quoteAmount": "0"
                """,
            ),
            expectedErrors = listOf("Quote amount must be greater than zero"),
        )
    }

    @Test
    fun `should return 400 when quote amount is negative`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "quoteAmount": "25000"
                """ to """
                    "quoteAmount": "-1"
                """,
            ),
            expectedErrors = listOf("Quote amount must be greater than zero"),
        )
    }

    @Test
    fun `should return 400 when quote amount has too many integer digits`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "quoteAmount": "25000"
                """ to """
                    "quoteAmount": "10000000000"
                """,
            ),
            expectedErrors = listOf("Quote amount must have at most 10 integer digits and 18 fraction digits"),
        )
    }

    @Test
    fun `should return 400 when quote amount has too many fraction digits`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "quoteAmount": "25000"
                """ to """
                    "quoteAmount": "0.1234567890123456789"
                """,
            ),
            expectedErrors = listOf("Quote amount must have at most 10 integer digits and 18 fraction digits"),
        )
    }

    @Test
    fun `should return 400 when unit price is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "unitPrice": "50000"
                """ to """
                    "unitPrice": null
                """,
            ),
            expectedErrors = listOf("Unit price cannot be null"),
        )
    }

    @Test
    fun `should return 400 when unit price is zero`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "unitPrice": "50000"
                """ to """
                    "unitPrice": "0"
                """,
            ),
            expectedErrors = listOf("Unit price must be greater than zero"),
        )
    }

    @Test
    fun `should return 400 when unit price is negative`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "unitPrice": "50000"
                """ to """
                    "unitPrice": "-1"
                """,
            ),
            expectedErrors = listOf("Unit price must be greater than zero"),
        )
    }

    @Test
    fun `should return 400 when occurred at is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "occurredAt": "2025-10-14T12:00:00"
                """ to """
                    "occurredAt": null
                """,
            ),
            expectedErrors = listOf("Occurred at cannot be null"),
        )
    }

    @Test
    fun `should return 400 when occurred at is in the future`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "occurredAt": "2025-10-14T12:00:00"
                """ to """
                    "occurredAt": "2099-01-01T00:00:00"
                """,
            ),
            expectedErrors = listOf("Occurred at must be in the past or present"),
        )
    }

    @Test
    fun `should return 400 when side is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "side": "BUY"
                """ to """
                    "side": null
                """,
            ),
            expectedErrors = listOf("Side cannot be null"),
        )
    }

    @Test
    fun `should return 400 when quote asset is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "quoteAsset": {"coingeckoId": "tether", "coinMarketCapId": 825}
                """ to """
                    "quoteAsset": null
                """,
            ),
            expectedErrors = listOf("Quote asset cannot be null"),
        )
    }

    @Test
    fun `should return 400 when quote asset CoinGecko ID is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coingeckoId": "tether"
                """ to """
                    "coingeckoId": null
                """,
            ),
            expectedErrors = listOf("CoinGecko ID cannot be null or blank"),
        )
    }

    @Test
    fun `should return 400 when quote asset CoinGecko ID is blank`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coingeckoId": "tether"
                """ to """
                    "coingeckoId": " "
                """,
            ),
            expectedErrors = listOf("CoinGecko ID cannot be null or blank"),
        )
    }

    @Test
    fun `should return 400 when quote asset CoinGecko ID is too long`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coingeckoId": "tether"
                """ to """
                    "coingeckoId": "${"x".repeat(256)}"
                """,
            ),
            expectedErrors = listOf("CoinGecko ID must be at most 255 characters"),
        )
    }

    @Test
    fun `should return 400 when quote asset CoinMarketCap ID is null`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coinMarketCapId": 825
                """ to """
                    "coinMarketCapId": null
                """,
            ),
            expectedErrors = listOf("CoinMarketCap ID cannot be null"),
        )
    }

    @Test
    fun `should return 400 when quote asset CoinMarketCap ID is zero`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coinMarketCapId": 825
                """ to """
                    "coinMarketCapId": 0
                """,
            ),
            expectedErrors = listOf("CoinMarketCap ID must be a positive number"),
        )
    }

    @Test
    fun `should return 400 when quote asset CoinMarketCap ID is negative`() {
        assertInvalidRequest(
            payload = payloadWith(
                """
                    "coinMarketCapId": 825
                """ to """
                    "coinMarketCapId": -1
                """,
            ),
            expectedErrors = listOf("CoinMarketCap ID must be a positive number"),
        )
    }

    @Test
    fun `should return 400 when fee amount is null`() {
        assertInvalidRequest(
            payload = payloadWithFee(
                """
                    "amount": "0.01"
                """ to """
                    "amount": null
                """,
            ),
            expectedErrors = listOf("Fee amount cannot be null"),
        )
    }

    @Test
    fun `should return 400 when fee amount is zero`() {
        assertInvalidRequest(
            payload = payloadWithFee(
                """
                    "amount": "0.01"
                """ to """
                    "amount": "0"
                """,
            ),
            expectedErrors = listOf("Fee amount must be greater than zero"),
        )
    }

    @Test
    fun `should return 400 when fee amount is negative`() {
        assertInvalidRequest(
            payload = payloadWithFee(
                """
                    "amount": "0.01"
                """ to """
                    "amount": "-1"
                """,
            ),
            expectedErrors = listOf("Fee amount must be greater than zero"),
        )
    }

    @Test
    fun `should return 400 when fee asset is null`() {
        assertInvalidRequest(
            payload = payloadWithFee(
                """
                    "asset": {"coingeckoId": "bitcoin", "coinMarketCapId": 1}
                """ to """
                    "asset": null
                """,
            ),
            expectedErrors = listOf("Fee asset cannot be null"),
        )
    }

    @Test
    fun `should return 400 when fee deducted-from-received-amount is null`() {
        assertInvalidRequest(
            payload = payloadWithFee(
                """
                    "deductedFromReceivedAmount": true
                """ to """
                    "deductedFromReceivedAmount": null
                """,
            ),
            expectedErrors = listOf("Fee deductedFromReceivedAmount cannot be null"),
        )
    }

    @Test
    fun `should return validation errors in sorted order when multiple fields are invalid`() {
        val payload = payloadWith(
            """
                "coingeckoId": "bitcoin"
            """ to """
                "coingeckoId": " "
            """,
            """
                "coinMarketCapId": 1
            """ to """
                "coinMarketCapId": 0
            """,
            """
                "baseQuantity": "0.5"
            """ to """
                "baseQuantity": "0"
            """,
            """
                "platformId": "$PLATFORM_ID"
            """ to """
                "platformId": null
            """,
            """
                "quoteAmount": "25000"
            """ to """
                "quoteAmount": "0"
            """,
            """
                "unitPrice": "50000"
            """ to """
                "unitPrice": "0"
            """,
            """
                "occurredAt": "2025-10-14T12:00:00"
            """ to """
                "occurredAt": "2099-01-01T00:00:00"
            """,
            """
                "side": "BUY"
            """ to """
                "side": null
            """,
            """
                "coingeckoId": "tether"
            """ to """
                "coingeckoId": " "
            """,
            """
                "coinMarketCapId": 825
            """ to """
                "coinMarketCapId": 0
            """,
        )
        val expectedErrors = listOf(
            "Base quantity must be greater than zero",
            "CoinGecko ID cannot be null or blank",
            "CoinGecko ID cannot be null or blank",
            "CoinMarketCap ID must be a positive number",
            "CoinMarketCap ID must be a positive number",
            "Occurred at must be in the past or present",
            "Platform ID cannot be null",
            "Quote amount must be greater than zero",
            "Side cannot be null",
            "Unit price must be greater than zero",
        )

        assertInvalidRequest(payload, expectedErrors)
    }

    @Test
    fun `should return 400 when side is not a supported enum value`() {
        assertUnreadableRequest(
            payload = payloadWith(
                """
                    "side": "BUY"
                """ to """
                    "side": "HOLD"
                """,
            ),
        )
    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-uuid", "123"])
    fun `should return 400 with the invalid UUID detail for transaction platformId`(invalidId: String) {
        val message = "Value '$invalidId' is not valid for field 'platformId'"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$message",
              "instance": "$ENDPOINT",
              "errors": ["$message"]
            }
        """

        mockMvc.post(ENDPOINT) {
            header("Idempotency-Key", IDEMPOTENCY_KEY)
            contentType = APPLICATION_JSON
            content = payloadWith(
                """
                    "platformId": "$PLATFORM_ID"
                """ to """
                    "platformId": "$invalidId"
                """,
            )
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 0) { cryptoTransactionServiceMock.makeCEXTransaction(any()) }
    }

    @Test
    fun `should return 400 when occurred at has an invalid format`() {
        assertUnreadableRequest(
            payload = payloadWith(
                """
                    "occurredAt": "2025-10-14T12:00:00"
                """ to """
                    "occurredAt": "not-a-date"
                """,
            ),
        )
    }

    @Test
    fun `should return 400 when base quantity is not a valid decimal`() {
        assertUnreadableRequest(
            payload = payloadWith(
                """
                    "baseQuantity": "0.5"
                """ to """
                    "baseQuantity": "not-a-number"
                """,
            ),
        )
    }

    @Test
    fun `should return 400 when idempotency key header is missing`() {
        mockMvc.post(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = VALID_TRANSACTION_PAYLOAD
        }.andExpect {
            status { isBadRequest() }
            content {
                json(
                    """
                        {
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Required request header 'Idempotency-Key' is missing",
                          "instance": "$ENDPOINT",
                          "errors": ["Required request header 'Idempotency-Key' is missing"]
                        }
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }

        verify(exactly = 0) { cryptoTransactionServiceMock.makeCEXTransaction(any()) }
    }

    @Test
    fun `should return 400 when idempotency key header is blank`() {
        mockMvc.post(ENDPOINT) {
            header("Idempotency-Key", " ")
            contentType = APPLICATION_JSON
            content = VALID_TRANSACTION_PAYLOAD
        }.andExpect {
            status { isBadRequest() }
            content {
                json(
                    """
                        {
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Header Idempotency-Key cannot be null or blank",
                          "instance": "$ENDPOINT",
                          "errors": ["Header Idempotency-Key cannot be null or blank"]
                        }
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }

        verify(exactly = 0) { cryptoTransactionServiceMock.makeCEXTransaction(any()) }
    }

    @Test
    fun `should return 400 when idempotency key header exceeds maximum length`() {
        mockMvc.post(ENDPOINT) {
            header("Idempotency-Key", "x".repeat(256))
            contentType = APPLICATION_JSON
            content = VALID_TRANSACTION_PAYLOAD
        }.andExpect {
            status { isBadRequest() }
            content {
                json(
                    """
                        {
                          "title": "Bad Request",
                          "status": 400,
                          "detail": "Header Idempotency-Key must be at most 255 characters",
                          "instance": "$ENDPOINT",
                          "errors": ["Header Idempotency-Key must be at most 255 characters"]
                        }
                    """,
                    JsonCompareMode.STRICT,
                )
            }
        }

        verify(exactly = 0) { cryptoTransactionServiceMock.makeCEXTransaction(any()) }
    }

    private fun payloadWith(vararg replacements: Pair<String, String>): String =
        replacements.fold(compactJson(VALID_TRANSACTION_PAYLOAD)) { payload, (from, to) ->
            payload.replace(compactJson(from), compactJson(to))
        }

    private fun payloadWithFee(vararg replacements: Pair<String, String>): String =
        replacements.fold(compactJson(VALID_TRANSACTION_PAYLOAD_WITH_FEE)) { payload, (from, to) ->
            payload.replace(compactJson(from), compactJson(to))
        }

    private fun compactJson(json: String): String = buildString(json.length) {
        var insideString = false
        var escaped = false

        json.forEach { character ->
            when {
                insideString -> {
                    append(character)
                    when {
                        escaped -> escaped = false
                        character.code == 92 -> escaped = true
                        character == '"' -> insideString = false
                    }
                }

                character == '"' -> {
                    insideString = true
                    append(character)
                }

                !character.isWhitespace() -> append(character)
            }
        }
    }

    private fun expectedValidationResponse(errors: List<String>): String {
        val errorArray = errors.joinToString(prefix = "[", postfix = "]") { """ "$it" """.trim() }
        return """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "$ENDPOINT",
              "errors": $errorArray
            }
        """
    }

    private fun assertInvalidRequest(payload: String, expectedErrors: List<String>) {
        mockMvc.post(ENDPOINT) {
            header("Idempotency-Key", IDEMPOTENCY_KEY)
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedValidationResponse(expectedErrors), JsonCompareMode.STRICT) }
        }

        verify(exactly = 0) { cryptoTransactionServiceMock.makeCEXTransaction(any()) }
    }

    private fun assertUnreadableRequest(payload: String) {
        mockMvc.post(ENDPOINT) {
            header("Idempotency-Key", IDEMPOTENCY_KEY)
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
        }

        verify(exactly = 0) { cryptoTransactionServiceMock.makeCEXTransaction(any()) }
    }
}
