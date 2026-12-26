package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.CryptoHoldingController
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.model.CryptoHoldingDetails
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHolding
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHoldings
import com.distasilucas.cryptobalancetracker.model.StablecoinHolding
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoCatalogCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoCatalogResponse
import com.distasilucas.cryptobalancetracker.service.CryptoHoldingService
import com.ninjasquad.springmockk.MockkBean
import io.mockk.checkUnnecessaryStub
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.verify
import io.mockk.verifySequence
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.put
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.UUID

private const val ENDPOINT = "/v1/cryptos/stablecoins"
private const val HOLDINGS_ENDPOINT = "/v1/cryptos/transaction-holdings"
private const val CRYPTO_CATALOG_ENDPOINT = "/v1/cryptos/catalog"
private const val PLATFORM_ID = "123e4567-e89b-12d3-a456-426614174000"
private const val HOLDING_ID = "223e4567-e89b-12d3-a456-426614174000"
private const val HOLDING_DETAILS_ENDPOINT = "/v1/cryptos/$HOLDING_ID"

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
    fun `should return holding details with 200`() {
        val response = CryptoHoldingDetails(
            id = UUID.fromString(HOLDING_ID),
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            cryptoName = "Bitcoin",
            cryptoTicker = "BTC",
            cryptoImage = "https://example.com/bitcoin.png",
            holding = BigDecimal("0.500000000000000000"),
            platformName = "BINANCE",
        )
        val expectedJson = """
            {
              "id": "$HOLDING_ID",
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "cryptoName": "Bitcoin",
              "cryptoTicker": "BTC",
              "cryptoImage": "https://example.com/bitcoin.png",
              "holding": "0.5",
              "platformName": "BINANCE"
            }
        """

        every { cryptoHoldingServiceMock.getHoldingById(UUID.fromString(HOLDING_ID)) } returns response

        mockMvc.get(HOLDING_DETAILS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getHoldingById(UUID.fromString(HOLDING_ID)) }
    }

    @Test
    fun `should include null when crypto image is unavailable`() {
        val expectedJson  = """
            {
              "id": "$HOLDING_ID",
              "coinGeckoId": "bitcoin",
              "coinMarketCapId": 1,
              "cryptoName": "Bitcoin",
              "cryptoTicker": "BTC",
              "cryptoImage": null,
              "holding": "0.5",
              "platformName": "BINANCE"
            }
        """

        every {
            cryptoHoldingServiceMock.getHoldingById(UUID.fromString(HOLDING_ID))
        } returns CryptoHoldingDetails(
            id = UUID.fromString(HOLDING_ID),
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            cryptoName = "Bitcoin",
            cryptoTicker = "BTC",
            cryptoImage = null,
            holding = BigDecimal("0.5"),
            platformName = "BINANCE",
        )

        mockMvc.get(HOLDING_DETAILS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getHoldingById(UUID.fromString(HOLDING_ID)) }
    }

    @Test
    fun `should return 404 when holding details are requested for an unknown ID`() {
        val holdingId = UUID.fromString(HOLDING_ID)
        val expectedJson = """
            {
              "title": "Not Found",
              "status": 404,
              "detail": "Holding with id $holdingId not found",
              "errors": ["Holding with id $holdingId not found"]
            }
        """

        every {
            cryptoHoldingServiceMock.getHoldingById(holdingId)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Holding with id $holdingId not found")

        mockMvc.get(HOLDING_DETAILS_ENDPOINT).andExpect {
            status { isNotFound() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getHoldingById(holdingId) }
    }

    @Test
    fun `should return 502 when crypto metadata is missing for an existing holding`() {
        val holdingId = UUID.fromString(HOLDING_ID)
        val expectedJson = """
            {
              "title": "Bad Gateway",
              "status": 502,
              "detail": "Crypto metadata unavailable for holding ID $holdingId",
              "errors": ["Crypto metadata unavailable for holding ID $holdingId"]
            }
        """

        every {
            cryptoHoldingServiceMock.getHoldingById(holdingId)
        } throws ResponseStatusException(
            HttpStatus.BAD_GATEWAY,
            "Crypto metadata unavailable for holding ID $holdingId"
        )

        mockMvc.get(HOLDING_DETAILS_ENDPOINT).andExpect {
            status { isBadGateway() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getHoldingById(holdingId) }
    }

    @Test
    fun `should return 400 when holding details are requested with malformed UUID`() {
        val invalidId = "not-a-uuid"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Invalid value $invalidId for holdingId",
              "errors": ["Invalid value $invalidId for holdingId"]
            }
        """

        mockMvc.get("/v1/cryptos/$invalidId").andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return the all-platform crypto catalog with 200`() {
        val expectedJson = """
            {
              "cryptos": [
                {
                  "coinGeckoId": "bitcoin",
                  "coinMarketCapId": 1,
                  "name": "Bitcoin",
                  "ticker": "BTC",
                  "image": "https://example.com/bitcoin.png"
                }
              ]
            }
        """

        every {
            cryptoHoldingServiceMock.getCryptoCatalog(null, false, false)
        } returns CryptoCatalogResponse(
            cryptos = listOf(
                CryptoCatalogCryptoResponse(
                    coinGeckoId = "bitcoin",
                    coinMarketCapId = 1L,
                    name = "Bitcoin",
                    ticker = "BTC",
                    image = "https://example.com/bitcoin.png",
                ),
            ),
        )

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getCryptoCatalog(null, false, false) }
    }

    @Test
    fun `should pass includeTracked to the catalog service`() {
        val expectedJson = """
            {
              "cryptos": [
                {
                  "coinGeckoId": "ethereum",
                  "coinMarketCapId": 1027,
                  "name": "Ethereum",
                  "ticker": "ETH",
                  "image": null
                }
              ]
            }
        """

        every {
            cryptoHoldingServiceMock.getCryptoCatalog(null, true, false)
        } returns CryptoCatalogResponse(
            cryptos = listOf(
                CryptoCatalogCryptoResponse(
                    coinGeckoId = "ethereum",
                    coinMarketCapId = 1027L,
                    name = "Ethereum",
                    ticker = "ETH",
                    image = null,
                ),
            ),
        )

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT) {
            param("includeTracked", "true")
        }.andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getCryptoCatalog(null, true, false) }
    }

    @Test
    fun `should filter the crypto catalog by platformId`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val expectedJson = """
            {
              "cryptos": [
                {
                  "coinGeckoId": "bitcoin",
                  "coinMarketCapId": 1,
                  "name": "Bitcoin",
                  "ticker": "BTC",
                  "image": null
                }
              ]
            }
        """

        every {
            cryptoHoldingServiceMock.getCryptoCatalog(platformId, false, false)
        } returns CryptoCatalogResponse(
            cryptos = listOf(
                CryptoCatalogCryptoResponse(
                    coinGeckoId = "bitcoin",
                    coinMarketCapId = 1L,
                    name = "Bitcoin",
                    ticker = "BTC",
                    image = null,
                ),
            ),
        )

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT) {
            param("platformId", PLATFORM_ID)
        }.andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getCryptoCatalog(platformId, false, false) }
    }

    @Test
    fun `should return an empty crypto catalog with 200`() {
        val expectedJson = """
            {
              "cryptos": []
            }
        """

        every {
            cryptoHoldingServiceMock.getCryptoCatalog(null, false, false)
        } returns CryptoCatalogResponse(emptyList())

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getCryptoCatalog(null, false, false) }
    }

    @Test
    fun `should return only stablecoins from the all-platform catalog with 200`() {
        val expectedJson = """
            {
              "cryptos": [
                {
                  "coinGeckoId": "tether",
                  "coinMarketCapId": 825,
                  "name": "Tether",
                  "ticker": "USDT",
                  "image": "https://example.com/tether.png"
                }
              ]
            }
        """

        every {
            cryptoHoldingServiceMock.getCryptoCatalog(null, false, true)
        } returns CryptoCatalogResponse(
            cryptos = listOf(
                CryptoCatalogCryptoResponse(
                    coinGeckoId = "tether",
                    coinMarketCapId = 825L,
                    name = "Tether",
                    ticker = "USDT",
                    image = "https://example.com/tether.png",
                ),
            ),
        )

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT) {
            param("stablecoinsOnly", "true")
        }.andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getCryptoCatalog(null, false, true) }
    }

    @Test
    fun `should filter stablecoins by platformId`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val expectedJson = """
            {
              "cryptos": [
                {
                  "coinGeckoId": "usd-coin",
                  "coinMarketCapId": 3408,
                  "name": "USDC",
                  "ticker": "USDC",
                  "image": null
                }
              ]
            }
        """

        every {
            cryptoHoldingServiceMock.getCryptoCatalog(platformId, false, true)
        } returns CryptoCatalogResponse(
            cryptos = listOf(
                CryptoCatalogCryptoResponse(
                    coinGeckoId = "usd-coin",
                    coinMarketCapId = 3408L,
                    name = "USDC",
                    ticker = "USDC",
                    image = null,
                ),
            ),
        )

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT) {
            param("platformId", PLATFORM_ID)
            param("stablecoinsOnly", "true")
        }.andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getCryptoCatalog(platformId, false, true) }
    }

    @Test
    fun `should return an empty stablecoin catalog with 200`() {
        every {
            cryptoHoldingServiceMock.getCryptoCatalog(null, false, true)
        } returns CryptoCatalogResponse(emptyList())

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT) {
            param("stablecoinsOnly", "true")
        }.andExpect {
            status { isOk() }
            content { json("""{"cryptos":[]}""", JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getCryptoCatalog(null, false, true) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-uuid", "123"])
    fun `should return 400 when stablecoin catalog platformId is malformed`(invalidId: String) {
        val message = "Invalid value $invalidId for platformId"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$message",
              "errors": ["$message"]
            }
        """

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT) {
            param("platformId", invalidId)
            param("stablecoinsOnly", "true")
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-uuid", "123"])
    fun `should return 400 when crypto catalog platformId is malformed`(invalidId: String) {
        val message = "Invalid value $invalidId for platformId"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$message",
              "errors": ["$message"]
            }
        """

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT) {
            param("platformId", invalidId)
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 404 when crypto catalog platformId does not exist`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val expectedJson = """
            {
              "title": "Not Found",
              "status": 404,
              "detail": "Platform with id $PLATFORM_ID not found",
              "errors": ["Platform with id $PLATFORM_ID not found"]
            }
        """

        every {
            cryptoHoldingServiceMock.getCryptoCatalog(platformId, false, false)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $PLATFORM_ID not found")

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT) {
            param("platformId", PLATFORM_ID)
        }.andExpect {
            status { isNotFound() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getCryptoCatalog(platformId, false, false) }
    }

    @Test
    fun `should reject includeTracked when platformId is provided`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val reason = "includeTracked cannot be used together with platformId"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$reason",
              "errors": ["$reason"]
            }
        """

        every {
            cryptoHoldingServiceMock.getCryptoCatalog(platformId, true, false)
        } throws ResponseStatusException(HttpStatus.BAD_REQUEST, reason)

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT) {
            param("platformId", PLATFORM_ID)
            param("includeTracked", "true")
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getCryptoCatalog(platformId, true, false) }
    }

    @Test
    fun `should reject combining includeTracked and stablecoinsOnly`() {
        val reason = "includeTracked cannot be used together with stablecoinsOnly"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$reason",
              "errors": ["$reason"]
            }
        """

        every {
            cryptoHoldingServiceMock.getCryptoCatalog(null, true, true)
        } throws ResponseStatusException(HttpStatus.BAD_REQUEST, reason)

        mockMvc.get(CRYPTO_CATALOG_ENDPOINT) {
            param("includeTracked", "true")
            param("stablecoinsOnly", "true")
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getCryptoCatalog(null, true, true) }
    }

    @Test
    fun `should return sellable and stablecoin holdings in separate lists`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val expectedJson = """
            {
              "sellableHoldings": [
                {
                  "coinGeckoId": "bitcoin",
                  "coinMarketCapId": 1,
                  "name": "Bitcoin",
                  "ticker": "BTC",
                  "image": "https://example.com/bitcoin.png",
                  "holding": "1.23"
                }
              ],
              "stablecoinHoldings": [
                {
                  "coinGeckoId": "tether",
                  "coinMarketCapId": 825,
                  "name": "Tether",
                  "ticker": "USDT",
                  "image": "https://example.com/tether.png",
                  "holding": "100"
                }
              ]
            }
        """

        every {
            cryptoHoldingServiceMock.getTransactionHoldings(platformId)
        } returns CryptoTransactionHoldings(
            listOf(
                CryptoTransactionHolding(
                    "bitcoin",
                    1L,
                    "Bitcoin",
                    "BTC",
                    BigDecimal("1.230000000000000000"),
                    image = "https://example.com/bitcoin.png",
                )
            ),
            listOf(
                CryptoTransactionHolding(
                    "tether",
                    825L,
                    "Tether",
                    "USDT",
                    BigDecimal("100.000000000000000000"),
                    image = "https://example.com/tether.png",
                )
            ),
        )

        mockMvc.get(HOLDINGS_ENDPOINT) {
            param("platformId", PLATFORM_ID)
        }.andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verifySequence {
            cryptoHoldingServiceMock.getTransactionHoldings(platformId)
        }
    }

    @Test
    fun `should return empty lists when platform has no holdings`() {
        val platformId = UUID.fromString(PLATFORM_ID)

        every {
            cryptoHoldingServiceMock.getTransactionHoldings(platformId)
        } returns CryptoTransactionHoldings(emptyList(), emptyList())

        mockMvc.get(HOLDINGS_ENDPOINT) {
            param("platformId", PLATFORM_ID)
        }.andExpect {
            status { isOk() }
            content {
                json(
                    """{"sellableHoldings":[],"stablecoinHoldings":[]}""",
                    JsonCompareMode.STRICT,
                )
            }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getTransactionHoldings(platformId) }
    }

    @Test
    fun `should reject holdings request without platformId`() {
        mockMvc.get(HOLDINGS_ENDPOINT).andExpect {
            status { isBadRequest() }
        }

    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-uuid", "123"])
    fun `should return 400 with the invalid UUID detail for holdings platformId`(invalidId: String) {
        val message = "Invalid value $invalidId for platformId"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$message",
              "errors": ["$message"]
            }
        """

        mockMvc.get(HOLDINGS_ENDPOINT) {
            param("platformId", invalidId)
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should return 404 when the platform does not exist`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val expectedJson = """
            {
              "title": "Not Found",
              "status": 404,
              "detail": "Platform with id $PLATFORM_ID not found",
              "errors": ["Platform with id $PLATFORM_ID not found"]
            }
        """

        every {
            cryptoHoldingServiceMock.getTransactionHoldings(platformId)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $PLATFORM_ID not found")

        mockMvc.get(HOLDINGS_ENDPOINT) {
            param("platformId", PLATFORM_ID)
        }.andExpect {
            status { isNotFound() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.getTransactionHoldings(platformId) }
    }

    @Test
    fun `should set stablecoin holding and return 200 with body`() {
        val payload = """
            {
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "quantity": 1.230000000000000000,
              "platformId": "$PLATFORM_ID"
            }
        """
        val expectedJson = """
            {
              "id": "$HOLDING_ID",
              "coinGeckoId": "tether",
              "coinMarketCapId": 825,
              "holding": "1.23",
              "platformId": "$PLATFORM_ID"
            }
        """
        val command = UpsertStablecoinHoldingCommand(
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            quantity = BigDecimal("1.230000000000000000"),
            platformId = UUID.fromString(PLATFORM_ID),
        )
        val holding = StablecoinHolding(
            id = UUID.fromString(HOLDING_ID),
            coinGeckoId = "tether",
            coinMarketCapId = 825L,
            holding = BigDecimal("1.230000000000000000"),
            platformId = UUID.fromString(PLATFORM_ID),
        )

        every { cryptoHoldingServiceMock.upsertStablecoinHolding(command) } returns holding

        mockMvc.put(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.upsertStablecoinHolding(command) }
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
              "errors": ["CoinGecko ID cannot be null or blank"]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": ["CoinGecko ID cannot be null or blank"]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": ["CoinMarketCap ID cannot be null"]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": ["CoinMarketCap ID must be a positive number"]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": ["CoinMarketCap ID must be a positive number"]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": ["Quantity cannot be null"]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": ["Quantity must be greater than zero"]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": ["Quantity must be greater than zero"]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": ["Quantity must have at most 20 integer digits and 18 fraction digits"]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": [
                "CoinGecko ID cannot be null or blank",
                "CoinMarketCap ID cannot be null",
                "Platform ID cannot be null",
                "Quantity cannot be null"
              ]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": [
                "Platform ID cannot be null",
                "Quantity cannot be null"
              ]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": [
                "CoinMarketCap ID cannot be null",
                "Platform ID cannot be null",
                "Quantity cannot be null"
              ]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": [
                "CoinGecko ID cannot be null or blank",
                "CoinMarketCap ID cannot be null",
                "Platform ID cannot be null"
              ]
            }
        """

        mockMvc.put(ENDPOINT) {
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
              "errors": ["Platform ID cannot be null"]
            }
        """

        mockMvc.put(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-uuid", "123"])
    fun `should return 400 with the invalid UUID detail for stablecoin holding platformId`(invalidId: String) {
        val message = "Value '$invalidId' is not valid for field 'platformId'"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$message",
              "errors": ["$message"]
            }
        """

        mockMvc.put(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = """
                {
                  "coinGeckoId": "tether",
                  "coinMarketCapId": 825,
                  "quantity": 100.0,
                  "platformId": "$invalidId"
                }
            """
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
        } throws ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Crypto with coingeckoId 'bitcoin' and coinMarketCapId '1' is not a stablecoin"
        )

        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Crypto with coingeckoId 'bitcoin' and coinMarketCapId '1' is not a stablecoin",
              "errors": ["Crypto with coingeckoId 'bitcoin' and coinMarketCapId '1' is not a stablecoin"]
            }
        """

        mockMvc.put(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.upsertStablecoinHolding(command) }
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
        } throws ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'"
        )

        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'",
              "errors": ["Symbol mismatch. CoinGecko has 'BTC' but CoinMarketCap has 'ETH'"]
            }
        """

        mockMvc.put(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.upsertStablecoinHolding(command) }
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
              "errors": ["Platform with id $PLATFORM_ID not found"]
            }
        """

        mockMvc.put(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isNotFound() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.upsertStablecoinHolding(command) }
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
        val expectedJson = """
            {
              "title": "Not Found",
              "status": 404,
              "detail": "Crypto with coingeckoId 'unknown' and coinMarketCapId '999' not found",
              "errors": ["Crypto with coingeckoId 'unknown' and coinMarketCapId '999' not found"]
            }
        """

        every {
            cryptoHoldingServiceMock.upsertStablecoinHolding(command)
        } throws ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Crypto with coingeckoId 'unknown' and coinMarketCapId '999' not found"
        )

        mockMvc.put(ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isNotFound() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoHoldingServiceMock.upsertStablecoinHolding(command) }
    }
}
