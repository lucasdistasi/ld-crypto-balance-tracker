package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.CryptoInsightsController
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoPriceChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightUsdValueResponse
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionPlatformResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformBalanceInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformsBalanceInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptosResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryBalancesResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryChange24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryCurrencyChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryPercentageChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformerResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.service.CryptoInsightsService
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
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.math.BigDecimal
import java.util.UUID

private const val TOP_CRYPTOS_ENDPOINT = "/v1/top-cryptos"
private const val INSIGHTS_SUMMARY_ENDPOINT = "/v1/insights"
private const val CRYPTO_CHANGES_ENDPOINT = "/v1/cryptos/change"
private const val ALL_CRYPTO_INSIGHTS_ENDPOINT = "/v1/insights/cryptos"
private const val CRYPTO_DISTRIBUTION_ENDPOINT = "/v1/insights/cryptos/balances"
private const val PLATFORM_DISTRIBUTION_ENDPOINT = "/v1/insights/platforms/balances"
private const val PLATFORMS_BALANCE_INSIGHTS_ENDPOINT = "/v1/insights/platforms"
private const val CRYPTO_INSIGHTS_ENDPOINT = "/v1/insights/cryptos/ethereum"
private const val PLATFORM_ID = "8b91be13-9e2f-4d33-91a6-284467c12df0"
private const val PLATFORM_INSIGHTS_ENDPOINT = "/v1/insights/platforms/$PLATFORM_ID"

@ExtendWith(SpringExtension::class)
@WebMvcTest(CryptoInsightsController::class)
class CryptoInsightsControllerMvcTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var cryptoInsightsService: CryptoInsightsService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(cryptoInsightsService)
        checkUnnecessaryStub(cryptoInsightsService)
    }

    @Test
    fun `should return the portfolio insights summary`() {
        val response = InsightsSummaryResponse(
            balances = SummaryBalancesResponse(
                total = SummaryTotalBalanceResponse(usd = "320.10", btc = null),
                liquidity = "84.00",
            ),
            change24h = SummaryChange24hResponse(
                usd = SummaryCurrencyChangeResponse("25.00", 8.47),
                btc = null,
            ),
            topPerformers24h = SummaryTopPerformers24hResponse(
                best = SummaryTopPerformerResponse(
                    id = "solana",
                    name = "Solana",
                    symbol = "SOL",
                    image = "https://example.com/sol.png",
                    price = CryptoInsightsPriceResponse("142.50"),
                    change24h = SummaryPercentageChangeResponse(5.65),
                ),
                worst = SummaryTopPerformerResponse(
                    id = "ethereum",
                    name = "Ethereum",
                    symbol = "ETH",
                    image = "https://example.com/eth.png",
                    price = CryptoInsightsPriceResponse("3120.40"),
                    change24h = SummaryPercentageChangeResponse(-1.42),
                ),
            ),
        )
        val expectedJson = """
            {
              "balances": {
                "total": {
                  "usd": "320.10",
                  "btc": null
                },
                "liquidity": "84.00"
              },
              "change24h": {
                "usd": {
                  "amount": "25.00",
                  "percentage": 8.47
                },
                "btc": null
              },
              "topPerformers24h": {
                "best": {
                  "id": "solana",
                  "name": "Solana",
                  "symbol": "SOL",
                  "image": "https://example.com/sol.png",
                  "price": {
                    "usd": "142.50"
                  },
                  "change24h": {
                    "percentage": 5.65
                  }
                },
                "worst": {
                  "id": "ethereum",
                  "name": "Ethereum",
                  "symbol": "ETH",
                  "image": "https://example.com/eth.png",
                  "price": {
                    "usd": "3120.40"
                  },
                  "change24h": {
                    "percentage": -1.42
                  }
                }
              }
            }
        """

        every { cryptoInsightsService.retrieveInsightsSummary() } returns response

        mockMvc.get(INSIGHTS_SUMMARY_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveInsightsSummary() }
    }

    @Test
    fun `should return top cryptos with 200`() {
        val expectedJson = """
            {
              "cryptos": [
                {
                  "ticker": "BTC",
                  "balance":1000.00
                },
                {
                  "ticker":"ETH",
                  "balance":750.00
                }
              ]
            }
        """

        every {
            cryptoInsightsService.retrieveTopCryptos()
        } returns TopCryptosResponse(
            cryptos = listOf(
                TopCryptoBalanceResponse("BTC", BigDecimal("1000.00")),
                TopCryptoBalanceResponse("ETH", BigDecimal("750.00")),
            ),
        )

        mockMvc.get(TOP_CRYPTOS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveTopCryptos() }
    }

    @Test
    fun `should return empty top crypto envelope with 200`() {
        every {
            cryptoInsightsService.retrieveTopCryptos()
        } returns TopCryptosResponse(cryptos = emptyList())

        mockMvc.get(TOP_CRYPTOS_ENDPOINT).andExpect {
            status { isOk() }
            content { json("""{"cryptos": []}""", JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveTopCryptos() }
    }

    @Test
    fun `should return all crypto insights including unavailable valuations`() {
        val response = AllCryptoInsightsResponse(
            balances = CryptoInsightsBalanceResponse("10000.00"),
            valuation = CryptoInsightsValuationResponse(complete = false, unpricedCryptoCount = 1),
            cryptos = listOf(
                AllCryptoInsightResponse(
                    coingeckoId = "bitcoin",
                    name = "Bitcoin",
                    symbol = "BTC",
                    image = null,
                    quantity = "0.1",
                    price = CryptoInsightUsdValueResponse("100000"),
                    balances = CryptoInsightUsdValueResponse("10000.00"),
                    allocationPercentage = 100.0,
                    priceChange = AllCryptoPriceChangeResponse(2.41, -1.2, 8.73),
                    valuationStatus = null,
                ),
                AllCryptoInsightResponse(
                    coingeckoId = "unknown-coin",
                    name = null,
                    symbol = null,
                    image = null,
                    quantity = "5",
                    price = CryptoInsightUsdValueResponse(null),
                    balances = CryptoInsightUsdValueResponse(null),
                    allocationPercentage = null,
                    priceChange = null,
                    valuationStatus = CryptoValuationStatus.UNAVAILABLE,
                ),
            ),
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "10000.00"
              },
              "valuation": {
                "complete": false,
                "unpricedCryptoCount": 1
              },
              "cryptos": [
                {
                  "coingeckoId": "bitcoin",
                  "name": "Bitcoin",
                  "symbol": "BTC",
                  "image": null,
                  "quantity": "0.1",
                  "price": {
                    "usd": "100000"
                  },
                  "balances": {
                    "usd": "10000.00"
                  },
                  "allocationPercentage": 100.0,
                  "priceChange": {
                    "changePercentageIn24h": 2.41,
                    "changePercentageIn7d": -1.2,
                    "changePercentageIn30d": 8.73
                  }
                },
                {
                  "coingeckoId": "unknown-coin",
                  "name": null,
                  "symbol": null,
                  "image": null,
                  "quantity": "5",
                  "price": {
                    "usd": null
                  },
                  "balances": {
                    "usd": null
                  },
                  "allocationPercentage": null,
                  "priceChange": null,
                  "valuationStatus": "UNAVAILABLE"
                }
              ]
            }
        """

        every { cryptoInsightsService.retrieveAllCryptoInsights() } returns response

        mockMvc.get(ALL_CRYPTO_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveAllCryptoInsights() }
    }

    @Test
    fun `should omit valuation markers when all crypto valuations are available`() {
        val response = AllCryptoInsightsResponse(
            balances = CryptoInsightsBalanceResponse("10.00"),
            cryptos = listOf(
                AllCryptoInsightResponse(
                    coingeckoId = "bitcoin",
                    name = "Bitcoin",
                    symbol = "BTC",
                    image = null,
                    quantity = "1",
                    price = CryptoInsightUsdValueResponse("10"),
                    balances = CryptoInsightUsdValueResponse("10.00"),
                    allocationPercentage = 100.0,
                    priceChange = AllCryptoPriceChangeResponse(1.0, 2.0, 3.0),
                    valuationStatus = null,
                ),
            ),
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "10.00"
              },
              "cryptos": [
                {
                  "coingeckoId": "bitcoin",
                  "name": "Bitcoin",
                  "symbol": "BTC",
                  "image": null,
                  "quantity": "1",
                  "price": {
                    "usd": "10"
                  },
                  "balances": {
                    "usd": "10.00"
                  },
                  "allocationPercentage": 100.0,
                  "priceChange": {
                    "changePercentageIn24h": 1.0,
                    "changePercentageIn7d": 2.0,
                    "changePercentageIn30d": 3.0
                  }
                }
              ]
            }
        """

        every { cryptoInsightsService.retrieveAllCryptoInsights() } returns response

        mockMvc.get(ALL_CRYPTO_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveAllCryptoInsights() }
    }

    @Test
    fun `should return crypto distribution with 200`() {
        val response = CryptoDistributionResponse(
            balances = CryptoDistributionBalanceResponse("8750.00"),
            topCryptosLimit = 10,
            cryptos = listOf(
                CryptoDistributionCryptoResponse(
                    coingeckoId = "ethereum",
                    name = "Ethereum",
                    symbol = "ETH",
                    image = "https://example.com/ethereum.png",
                    balances = CryptoDistributionBalanceResponse("8750.00"),
                    allocationPercentage = 100.0,
                ),
            ),
            others = null,
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "8750.00"
              },
              "topCryptosLimit": 10,
              "cryptos": [
                {
                  "coingeckoId": "ethereum",
                  "name": "Ethereum",
                  "symbol": "ETH",
                  "image": "https://example.com/ethereum.png",
                  "balances": {
                    "usd": "8750.00"
                  },
                  "allocationPercentage": 100.0
                }
              ],
              "others": null
            }
        """

        every { cryptoInsightsService.retrieveCryptoDistribution() } returns response

        mockMvc.get(CRYPTO_DISTRIBUTION_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveCryptoDistribution() }
    }

    @Test
    fun `should return empty crypto distribution with 200`() {
        val response = CryptoDistributionResponse(
            balances = CryptoDistributionBalanceResponse("0.00"),
            topCryptosLimit = 10,
            cryptos = emptyList(),
            others = null,
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "0.00"
              },
              "topCryptosLimit": 10,
              "cryptos": [],
              "others": null
            }
        """

        every { cryptoInsightsService.retrieveCryptoDistribution() } returns response

        mockMvc.get(CRYPTO_DISTRIBUTION_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveCryptoDistribution() }
    }

    @Test
    fun `should return platform distribution with 200`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val response = PlatformDistributionResponse(
            balances = PlatformDistributionBalanceResponse("7000.00"),
            topPlatformsLimit = 10,
            platforms = listOf(
                PlatformDistributionPlatformResponse(
                    id = platformId,
                    name = "BINANCE",
                    type = "CEX",
                    balances = PlatformDistributionBalanceResponse("7000.00"),
                    allocationPercentage = 100.0,
                ),
            ),
            others = null,
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "7000.00"
              },
              "topPlatformsLimit": 10,
              "platforms": [
                {
                  "id": "$PLATFORM_ID",
                  "name": "BINANCE",
                  "type": "CEX",
                  "balances": {
                    "usd": "7000.00"
                  },
                  "allocationPercentage": 100.0
                }
              ],
              "others": null
            }
        """

        every { cryptoInsightsService.retrievePlatformsDistribution() } returns response

        mockMvc.get(PLATFORM_DISTRIBUTION_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrievePlatformsDistribution() }
    }

    @Test
    fun `should return empty platform distribution with 200`() {
        val response = PlatformDistributionResponse(
            balances = PlatformDistributionBalanceResponse("0.00"),
            topPlatformsLimit = 10,
            platforms = emptyList(),
            others = null,
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "0.00"
              },
              "topPlatformsLimit": 10,
              "platforms": [],
              "others": null
            }
        """

        every { cryptoInsightsService.retrievePlatformsDistribution() } returns response

        mockMvc.get(PLATFORM_DISTRIBUTION_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrievePlatformsDistribution() }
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
                    balances = PlatformInsightsBalanceResponse("7000.00"),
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
                    "usd": "7000.00"
                  },
                  "allocationPercentage": 100.0
                }
              ]
            }
        """

        every { cryptoInsightsService.retrievePlatformsBalanceInsights() } returns response

        mockMvc.get(PLATFORMS_BALANCE_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrievePlatformsBalanceInsights() }
    }

    @Test
    fun `should return an empty platform balance envelope with 200`() {
        every {
            cryptoInsightsService.retrievePlatformsBalanceInsights()
        } returns PlatformsBalanceInsightsResponse(platforms = emptyList())

        mockMvc.get(PLATFORMS_BALANCE_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json("""{"platforms": []}""", JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrievePlatformsBalanceInsights() }
    }

    @Test
    fun `should return crypto changes with 200`() {
        val expectedJson = """
            {
              "cryptos": [
                {
                          "coingeckoId": "bitcoin",
                          "symbol": "BTC",
                          "price": 67250.25,
                "percentageChange": 2.45
              },
              {
                          "coingeckoId": "ethereum",
                          "symbol": "ETH",
                          "price": 3520.10,
                "percentageChange": -1.20
              }
              ]
            }
        """

        every {
            cryptoInsightsService.retrieveCryptoChanges()
        } returns CryptoChangesResponse(
            cryptos = listOf(
                CryptoChangeResponse("bitcoin", "BTC", BigDecimal("67250.25"), 2.45, null),
                CryptoChangeResponse("ethereum", "ETH", BigDecimal("3520.10"), -1.20, null),
            ),
        )

        mockMvc.get(CRYPTO_CHANGES_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveCryptoChanges() }
    }

    @Test
    fun `should return empty crypto changes envelope with 200`() {
        every {
            cryptoInsightsService.retrieveCryptoChanges()
        } returns CryptoChangesResponse(cryptos = emptyList())

        mockMvc.get(CRYPTO_CHANGES_ENDPOINT).andExpect {
            status { isOk() }
            content { json("""{"cryptos": []}""", JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveCryptoChanges() }
    }

    @Test
    fun `should return crypto insights with 200`() {
        val response = CryptoInsightsResponse(
            cryptoInfo = CryptoInsightsInfoResponse(
                coingeckoId = "ethereum",
                name = "Ethereum",
                symbol = "ETH",
                image = "https://example.com/ethereum.png",
                price = CryptoInsightsPriceResponse("3500.00"),
            ),
            quantity = "2.5",
            balances = CryptoInsightsBalanceResponse("8750.00"),
            topPlatformsLimit = 10,
            platforms = listOf(
                CryptoPlatformInsightResponse(
                    platformId = UUID.fromString("3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60"),
                    platformName = "BINANCE",
                    quantity = "2.5",
                    balances = CryptoInsightsBalanceResponse("8750.00"),
                    allocationPercentage = 100.0,
                ),
            ),
            others = null,
        )
        val expectedJson = """
            {
              "cryptoInfo": {
                "coingeckoId": "ethereum",
                "name": "Ethereum",
                "symbol": "ETH",
                "image": "https://example.com/ethereum.png",
                "price": {
                  "usd": "3500.00"
                }
              },
              "quantity": "2.5",
              "balances": {
                "usd": "8750.00"
              },
              "topPlatformsLimit": 10,
              "platforms": [
                {
                  "platformId": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                  "platformName": "BINANCE",
                  "quantity": "2.5",
                  "balances": {
                    "usd": "8750.00"
                  },
                  "allocationPercentage": 100.0
                }
              ],
              "others": null
            }
        """

        every {
            cryptoInsightsService.retrieveCryptoInsights("ethereum")
        } returns response

        mockMvc.get(CRYPTO_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveCryptoInsights("ethereum") }
    }

    @Test
    fun `should return platform insights with 200`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val response = PlatformInsightsResponse(
            platformInfo = PlatformInsightsInfoResponse(platformId, "BINANCE", "CEX"),
            balances = PlatformInsightsBalanceResponse("7000.00"),
            topCryptosLimit = 10,
            cryptos = listOf(
                PlatformCryptoInsightResponse(
                    holdingId = UUID.fromString("22fe40f0-8266-4cf5-bc99-0c25bb08f82c"),
                    coingeckoId = "bitcoin",
                    name = "Bitcoin",
                    symbol = "BTC",
                    image = "https://example.com/bitcoin.png",
                    quantity = "0.1",
                    balances = PlatformInsightsBalanceResponse("7000.00"),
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
                "usd": "7000.00"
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
                    "usd": "7000.00"
                  },
                  "allocationPercentage": 100.0
                }
              ],
              "others": null
            }
        """

        every { cryptoInsightsService.retrievePlatformInsights(platformId) } returns response

        mockMvc.get(PLATFORM_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrievePlatformInsights(platformId) }
    }

    @Test
    fun `should return platform insights with no cryptos and 200`() {
        val platformId = UUID.fromString(PLATFORM_ID)
        val response = PlatformInsightsResponse(
            platformInfo = PlatformInsightsInfoResponse(platformId, "BINANCE", "CEX"),
            balances = PlatformInsightsBalanceResponse("0.00"),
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
                "usd": "0.00"
              },
              "topCryptosLimit": 10,
              "cryptos": [],
              "others": null
            }
        """

        every { cryptoInsightsService.retrievePlatformInsights(platformId) } returns response

        mockMvc.get(PLATFORM_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsService.retrievePlatformInsights(platformId) }
    }
}
