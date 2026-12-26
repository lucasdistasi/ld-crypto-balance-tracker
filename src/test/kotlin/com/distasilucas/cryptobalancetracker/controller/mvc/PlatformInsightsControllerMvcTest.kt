package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.PlatformInsightsController
import com.distasilucas.cryptobalancetracker.model.response.PlatformBalanceInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionPlatformResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformsBalanceInsightsResponse
import com.distasilucas.cryptobalancetracker.service.PlatformInsightsService
import com.ninjasquad.springmockk.MockkBean
import io.mockk.checkUnnecessaryStub
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.verify
import java.math.BigDecimal
import java.util.UUID
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

private const val PLATFORM_DISTRIBUTION_ENDPOINT = "/v1/insights/platforms/balances"
private const val PLATFORMS_BALANCE_INSIGHTS_ENDPOINT = "/v1/insights/platforms"
private const val PLATFORM_ID = "8b91be13-9e2f-4d33-91a6-284467c12df0"
private const val PLATFORM_INSIGHTS_ENDPOINT = "/v1/insights/platforms/$PLATFORM_ID"

@ExtendWith(SpringExtension::class)
@WebMvcTest(PlatformInsightsController::class)
class PlatformInsightsControllerMvcTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var platformInsightsServiceMock: PlatformInsightsService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(platformInsightsServiceMock)
        checkUnnecessaryStub(platformInsightsServiceMock)
    }

    @Test
    fun `should return platform distribution with 200`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val response = PlatformDistributionResponse(
            balances = PlatformDistributionBalanceResponse(BigDecimal("7000")),
            topPlatformsLimit = 10,
            platforms = listOf(
                PlatformDistributionPlatformResponse(
                    id = platformId,
                    name = "BINANCE",
                    type = "CEX",
                    balances = PlatformDistributionBalanceResponse(BigDecimal("7000")),
                    allocationPercentage = 100.0,
                ),
            ),
            others = null,
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "7000"
              },
              "topPlatformsLimit": 10,
              "platforms": [
                {
                  "id": "$PLATFORM_ID",
                  "name": "BINANCE",
                  "type": "CEX",
                  "balances": {
                    "usd": "7000"
                  },
                  "allocationPercentage": 100.0
                }
              ],
              "others": null
            }
        """

        every { platformInsightsServiceMock.retrievePlatformsDistribution() } returns response

        mockMvc.get(PLATFORM_DISTRIBUTION_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { platformInsightsServiceMock.retrievePlatformsDistribution() }
    }

    @Test
    fun `should return empty platform distribution with 200`() {
        val response = PlatformDistributionResponse(
            balances = PlatformDistributionBalanceResponse(BigDecimal.ZERO),
            topPlatformsLimit = 10,
            platforms = emptyList(),
            others = null,
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "0"
              },
              "topPlatformsLimit": 10,
              "platforms": [],
              "others": null
            }
        """

        every { platformInsightsServiceMock.retrievePlatformsDistribution() } returns response

        mockMvc.get(PLATFORM_DISTRIBUTION_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { platformInsightsServiceMock.retrievePlatformsDistribution() }
    }

    @Test
    fun `should return all platform balance insights with 200`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val response = PlatformsBalanceInsightsResponse(
            platforms = listOf(
                PlatformBalanceInsightResponse(
                    id = platformId,
                    name = "BINANCE",
                    type = "CEX",
                    balances = PlatformInsightsBalanceResponse(BigDecimal("7000")),
                    allocationPercentage = 100.0,
                ),
            ),
        )
        val expectedJson = """
            {
              "platforms": [
                {
                  "id": "$PLATFORM_ID",
                  "name": "BINANCE",
                  "type": "CEX",
                  "balances": {
                    "usd": "7000"
                  },
                  "allocationPercentage": 100.0
                }
              ]
            }
        """

        every { platformInsightsServiceMock.retrievePlatformsBalanceInsights() } returns response

        mockMvc.get(PLATFORMS_BALANCE_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { platformInsightsServiceMock.retrievePlatformsBalanceInsights() }
    }

    @Test
    fun `should return an empty platform balance envelope with 200`() {
        val expectedJson = """
            {
              "platforms": []
            }
        """

        every {
            platformInsightsServiceMock.retrievePlatformsBalanceInsights()
        } returns PlatformsBalanceInsightsResponse(platforms = emptyList())

        mockMvc.get(PLATFORMS_BALANCE_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { platformInsightsServiceMock.retrievePlatformsBalanceInsights() }
    }

    @Test
    fun `should return platform insights with 200`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val response = PlatformInsightsResponse(
            platformInfo = PlatformInsightsInfoResponse(platformId, "BINANCE", "CEX"),
            balances = PlatformInsightsTotalBalanceResponse(
                usd = BigDecimal("7000"),
                btc = BigDecimal("0.2"),
            ),
            topCryptosLimit = 10,
            cryptos = listOf(
                PlatformCryptoInsightResponse(
                    holdingId = UUID.fromString("22fe40f0-8266-4cf5-bc99-0c25bb08f82c"),
                    coingeckoId = "bitcoin",
                    name = "Bitcoin",
                    symbol = "BTC",
                    image = "https://example.com/bitcoin.png",
                    quantity = BigDecimal("0.1"),
                    balances = PlatformInsightsBalanceResponse(BigDecimal("7000")),
                    allocationPercentage = 100.0,
                ),
            ),
            others = null,
        )
        val expectedJson = """
            {
              "platformInfo": {
                "id": "$PLATFORM_ID",
                "name": "BINANCE",
                "type": "CEX"
              },
              "balances": {
                "usd": "7000",
                "btc": "0.2"
              },
              "topCryptosLimit": 10,
              "cryptos": [
                {
                  "holdingId": "22fe40f0-8266-4cf5-bc99-0c25bb08f82c",
                  "coingeckoId": "bitcoin",
                  "name": "Bitcoin",
                  "symbol": "BTC",
                  "image": "https://example.com/bitcoin.png",
                  "quantity": "0.1",
                  "balances": {
                    "usd": "7000"
                  },
                  "allocationPercentage": 100.0
                }
              ],
              "others": null
            }
        """

        every { platformInsightsServiceMock.retrievePlatformInsights(platformId) } returns response

        mockMvc.get(PLATFORM_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { platformInsightsServiceMock.retrievePlatformInsights(platformId) }
    }

    @Test
    fun `should return platform insights with no cryptos and 200`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val response = PlatformInsightsResponse(
            platformInfo = PlatformInsightsInfoResponse(platformId, "BINANCE", "CEX"),
            balances = PlatformInsightsTotalBalanceResponse(
                usd = BigDecimal.ZERO,
                btc = BigDecimal.ZERO,
            ),
            topCryptosLimit = 10,
            cryptos = emptyList(),
            others = null,
        )
        val expectedJson = """
            {
              "platformInfo": {
                "id": "$PLATFORM_ID",
                "name": "BINANCE",
                "type": "CEX"
              },
              "balances": {
                "usd": "0",
                "btc": "0"
              },
              "topCryptosLimit": 10,
              "cryptos": [],
              "others": null
            }
        """

        every { platformInsightsServiceMock.retrievePlatformInsights(platformId) } returns response

        mockMvc.get(PLATFORM_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { platformInsightsServiceMock.retrievePlatformInsights(platformId) }
    }

    @Test
    fun `should return null BTC balance when no BTC prices are available`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val response = PlatformInsightsResponse(
            platformInfo = PlatformInsightsInfoResponse(platformId, "BINANCE", "CEX"),
            balances = PlatformInsightsTotalBalanceResponse(
                usd = BigDecimal("100"),
                btc = null,
            ),
            cryptos = emptyList(),
        )
        val expectedJson = """
            {
              "platformInfo": {
                "id": "$PLATFORM_ID",
                "name": "BINANCE",
                "type": "CEX"
              },
              "balances": {
                "usd": "100",
                "btc": null
              },
              "topCryptosLimit": 10,
              "cryptos": [],
              "others": null
            }
        """

        every { platformInsightsServiceMock.retrievePlatformInsights(platformId) } returns response

        mockMvc.get(PLATFORM_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { platformInsightsServiceMock.retrievePlatformInsights(platformId) }
    }
}
