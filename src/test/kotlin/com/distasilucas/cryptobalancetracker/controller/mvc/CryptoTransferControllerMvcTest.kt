package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.CryptoTransferController
import com.distasilucas.cryptobalancetracker.model.command.CryptoReference
import com.distasilucas.cryptobalancetracker.model.command.TransferCryptoCommand
import com.distasilucas.cryptobalancetracker.model.command.TransferFeeCommand
import com.distasilucas.cryptobalancetracker.service.CryptoTransferService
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
import java.util.*

private const val TRANSFER_ENDPOINT = "/v1/cryptos/transfers"
private const val HOLDING_ID = "323e4567-e89b-12d3-a456-426614174000"
private const val TARGET_PLATFORM_ID = "223e4567-e89b-12d3-a456-426614174000"
private const val TRANSFER_IDEMPOTENCY_KEY = "mvc-transfer-key"

@ExtendWith(SpringExtension::class)
@WebMvcTest(CryptoTransferController::class)
class CryptoTransferControllerMvcTest(
    @param:Autowired private val mockMvc: MockMvc,
) {

    @MockkBean
    private lateinit var cryptoTransferServiceMock: CryptoTransferService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(cryptoTransferServiceMock)
        checkUnnecessaryStub(cryptoTransferServiceMock)
    }

    @Test
    fun `should return 204 and map a transfer with fee`() {
        val command = TransferCryptoCommand(
            idempotencyKey = TRANSFER_IDEMPOTENCY_KEY,
            holdingId = UUID.fromString(HOLDING_ID),
            targetPlatformId = UUID.fromString(TARGET_PLATFORM_ID),
            quantityToTransfer = BigDecimal("1"),
            sendFullQuantity = false,
            fee = TransferFeeCommand(
                amount = BigDecimal("0.01"),
                asset = CryptoReference("ethereum", 1027L),
            ),
        )

        every { cryptoTransferServiceMock.transfer(command) } returns Unit

        mockMvc.post(TRANSFER_ENDPOINT) {
            header("Idempotency-Key", TRANSFER_IDEMPOTENCY_KEY)
            contentType = APPLICATION_JSON
            content = validPayload
        }.andExpect {
            status { isNoContent() }
            content { string("") }
        }

        verify(exactly = 1) { cryptoTransferServiceMock.transfer(command) }
    }

    @Test
    fun `should accept a transfer without an optional fee`() {
        val command = TransferCryptoCommand(
            idempotencyKey = TRANSFER_IDEMPOTENCY_KEY,
            holdingId = UUID.fromString(HOLDING_ID),
            targetPlatformId = UUID.fromString(TARGET_PLATFORM_ID),
            quantityToTransfer = BigDecimal("1"),
            sendFullQuantity = false,
            fee = null,
        )

        every { cryptoTransferServiceMock.transfer(command) } returns Unit

        mockMvc.post(TRANSFER_ENDPOINT) {
            header("Idempotency-Key", TRANSFER_IDEMPOTENCY_KEY)
            contentType = APPLICATION_JSON
            content = validPayloadWithoutFee
        }.andExpect {
            status { isNoContent() }
        }

        verify(exactly = 1) { cryptoTransferServiceMock.transfer(command) }
    }

    @Test
    fun `should reject a fee with missing amount`() {
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Fee amount cannot be null"]
            }
        """

        mockMvc.post(TRANSFER_ENDPOINT) {
            header("Idempotency-Key", TRANSFER_IDEMPOTENCY_KEY)
            contentType = APPLICATION_JSON
            content = validPayload.replace("\"amount\": \"0.01\"", "\"amount\": null")
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should reject a fee with invalid asset identifiers`() {
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["CoinGecko ID cannot be null or blank", "CoinMarketCap ID cannot be null"]
            }
        """

        mockMvc.post(TRANSFER_ENDPOINT) {
            header("Idempotency-Key", TRANSFER_IDEMPOTENCY_KEY)
            contentType = APPLICATION_JSON
            content = validPayload
                .replace("\"coingeckoId\": \"ethereum\"", "\"coingeckoId\": null")
                .replace("\"coinMarketCapId\": 1027", "\"coinMarketCapId\": null")
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-0.01"])
    fun `should reject zero or negative transfer quantities`(quantity: String) {
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Quantity to transfer must be greater than zero"]
            }
        """

        mockMvc.post(TRANSFER_ENDPOINT) {
            header("Idempotency-Key", TRANSFER_IDEMPOTENCY_KEY)
            contentType = APPLICATION_JSON
            content = validPayload.replace("\"quantityToTransfer\": \"1\"", "\"quantityToTransfer\": \"$quantity\"")
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-0.01"])
    fun `should reject zero or negative fees when fee asset differs from the transferred asset`(amount: String) {
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": ["Fee amount must be greater than zero"]
            }
        """

        mockMvc.post(TRANSFER_ENDPOINT) {
            header("Idempotency-Key", TRANSFER_IDEMPOTENCY_KEY)
            contentType = APPLICATION_JSON
            content = validPayload.replace("\"amount\": \"0.01\"", "\"amount\": \"$amount\"")
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    private val transferFeeJson = """
        {
          "amount": "0.01",
          "asset": {
            "coingeckoId": "ethereum",
            "coinMarketCapId": 1027
          }
        }
    """.trimIndent()

    private val validPayload = """
        {
          "holdingId": "$HOLDING_ID",
          "targetPlatformId": "$TARGET_PLATFORM_ID",
          "quantityToTransfer": "1",
          "sendFullQuantity": false,
          "fee": $transferFeeJson
        }
    """

    private val validPayloadWithoutFee = """
        {
          "holdingId": "$HOLDING_ID",
          "targetPlatformId": "$TARGET_PLATFORM_ID",
          "quantityToTransfer": "1"
        }
    """
}
