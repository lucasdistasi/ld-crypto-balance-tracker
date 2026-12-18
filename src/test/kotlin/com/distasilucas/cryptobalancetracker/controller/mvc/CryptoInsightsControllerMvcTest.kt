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
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightUsdValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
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
                total = SummaryTotalBalanceResponse(usd = BigDecimal("320.1"), btc = null),
                liquidity = BigDecimal("84"),
            ),
            change24h = SummaryChange24hResponse(
                usd = SummaryCurrencyChangeResponse(BigDecimal("25"), 8.47),
                btc = null,
            ),
            topPerformers24h = SummaryTopPerformers24hResponse(
                best = SummaryTopPerformerResponse(
                    id = "solana",
                    name = "Solana",
                    symbol = "SOL",
                    image = "https://example.com/sol.png",
                    price = CryptoInsightsPriceResponse(BigDecimal("142.5"), BigDecimal("0.0035625")),
                    change24h = SummaryPercentageChangeResponse(5.65),
                ),
                worst = SummaryTopPerformerResponse(
                    id = "ethereum",
                    name = "Ethereum",
                    symbol = "ETH",
                    image = "https://example.com/eth.png",
                    price = CryptoInsightsPriceResponse(BigDecimal("3120.4"), BigDecimal("0.07801")),
                    change24h = SummaryPercentageChangeResponse(-1.42),
                ),
            ),
        )
        val expectedJson = """
            {
              "balances": {
                "total": {
                  "usd": "320.1",
                  "btc": null
                },
                "liquidity": "84"
              },
              "change24h": {
                "usd": {
                  "amount": "25",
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
                    "usd": "142.5",
                    "btc": "0.0035625"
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
                    "usd": "3120.4",
                    "btc": "0.07801"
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
                  "balance": "1000"
                },
                {
                  "ticker": "ETH",
                  "balance": "750"
                }
              ]
            }
        """

        every {
            cryptoInsightsService.retrieveTopCryptos()
        } returns TopCryptosResponse(
            cryptos = listOf(
                TopCryptoBalanceResponse("BTC", BigDecimal("1000.000000000000000000")),
                TopCryptoBalanceResponse("ETH", BigDecimal("750.000000000000000000")),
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
        val expectedJson = """
            {
              "cryptos": []
            }
        """

        every {
            cryptoInsightsService.retrieveTopCryptos()
        } returns TopCryptosResponse(cryptos = emptyList())

        mockMvc.get(TOP_CRYPTOS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveTopCryptos() }
    }

    @Test
    fun `should return all crypto insights including unavailable valuations`() {
        val response = AllCryptoInsightsResponse(
            balances = CryptoInsightsBalanceResponse(BigDecimal("10000")),
            valuation = CryptoInsightsValuationResponse(complete = false, unpricedCryptoCount = 1),
            cryptos = listOf(
                AllCryptoInsightResponse(
                    coingeckoId = "bitcoin",
                    name = "Bitcoin",
                    symbol = "BTC",
                    image = null,
                    quantity = BigDecimal("0.1"),
                    price = CryptoInsightPriceResponse(BigDecimal("100000"), BigDecimal.ONE),
                    balances = CryptoInsightUsdValueResponse(BigDecimal("10000")),
                    allocationPercentage = 100.0,
                    priceChange = AllCryptoPriceChangeResponse(2.41, -1.2, 8.73),
                    valuationStatus = null,
                ),
                AllCryptoInsightResponse(
                    coingeckoId = "unknown-coin",
                    name = null,
                    symbol = null,
                    image = null,
                    quantity = BigDecimal("5"),
                    price = CryptoInsightPriceResponse(null),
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
                "usd": "10000"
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
                    "usd": "100000",
                    "btc": "1"
                  },
                  "balances": {
                    "usd": "10000"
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
                    "usd": null,
                    "btc": null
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
            balances = CryptoInsightsBalanceResponse(BigDecimal("10")),
            cryptos = listOf(
                AllCryptoInsightResponse(
                    coingeckoId = "bitcoin",
                    name = "Bitcoin",
                    symbol = "BTC",
                    image = null,
                    quantity = BigDecimal("1"),
                    price = CryptoInsightPriceResponse(BigDecimal("10")),
                    balances = CryptoInsightUsdValueResponse(BigDecimal("10")),
                    allocationPercentage = 100.0,
                    priceChange = AllCryptoPriceChangeResponse(1.0, 2.0, 3.0),
                    valuationStatus = null,
                ),
            ),
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "10"
              },
              "cryptos": [
                {
                  "coingeckoId": "bitcoin",
                  "name": "Bitcoin",
                  "symbol": "BTC",
                  "image": null,
                  "quantity": "1",
                  "price": {
                    "usd": "10",
                    "btc": null
                  },
                  "balances": {
                    "usd": "10"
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
            balances = CryptoDistributionBalanceResponse(BigDecimal("8750")),
            topCryptosLimit = 10,
            cryptos = listOf(
                CryptoDistributionCryptoResponse(
                    coingeckoId = "ethereum",
                    name = "Ethereum",
                    symbol = "ETH",
                    image = "https://example.com/ethereum.png",
                    balances = CryptoDistributionBalanceResponse(BigDecimal("8750")),
                    allocationPercentage = 100.0,
                ),
            ),
            others = null,
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "8750"
              },
              "topCryptosLimit": 10,
              "cryptos": [
                {
                  "coingeckoId": "ethereum",
                  "name": "Ethereum",
                  "symbol": "ETH",
                  "image": "https://example.com/ethereum.png",
                  "balances": {
                    "usd": "8750"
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
            balances = CryptoDistributionBalanceResponse(BigDecimal.ZERO),
            topCryptosLimit = 10,
            cryptos = emptyList(),
            others = null,
        )
        val expectedJson = """
            {
              "balances": {
                "usd": "0"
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
        val expectedJson = """
            {
              "platforms": []
            }
        """

        every {
            cryptoInsightsService.retrievePlatformsBalanceInsights()
        } returns PlatformsBalanceInsightsResponse(platforms = emptyList())

        mockMvc.get(PLATFORMS_BALANCE_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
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
                  "price": "67250.25",
                  "percentageChange": 2.45
                },
                {
                  "coingeckoId": "ethereum",
                  "symbol": "ETH",
                  "price": "3520.1",
                  "percentageChange": -1.2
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
        val expectedJson = """
            {
              "cryptos": []
            }
        """

        every {
            cryptoInsightsService.retrieveCryptoChanges()
        } returns CryptoChangesResponse(cryptos = emptyList())

        mockMvc.get(CRYPTO_CHANGES_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveCryptoChanges() }
    }

    @Test
    fun `should serialize monetary prices as normalized JSON strings`() {
        val expectedJson = """
            {
              "cryptos": [
                {
                  "coingeckoId": "first",
                  "symbol": "ONE",
                  "price": "1.23",
                  "percentageChange": 3.0
                },
                {
                  "coingeckoId": "second",
                  "symbol": "TWO",
                  "price": "1",
                  "percentageChange": 2.0
                },
                {
                  "coingeckoId": "third",
                  "symbol": "THR",
                  "price": "1000",
                  "percentageChange": 1.0
                }
              ]
            }
        """

        every {
            cryptoInsightsService.retrieveCryptoChanges()
        } returns CryptoChangesResponse(
            cryptos = listOf(
                CryptoChangeResponse("first", "ONE", BigDecimal("1.230000000000000000"), 3.0, null),
                CryptoChangeResponse("second", "TWO", BigDecimal("1.000000000000000000"), 2.0, null),
                CryptoChangeResponse("third", "THR", BigDecimal("1000.000000000000000000"), 1.0, null),
            ),
        )

        mockMvc.get(CRYPTO_CHANGES_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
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
                price = CryptoInsightsPriceResponse(BigDecimal("3500"), BigDecimal("0.0875")),
            ),
            quantity = BigDecimal("2.5"),
            balances = CryptoInsightsBalanceResponse(BigDecimal("8750")),
            topPlatformsLimit = 10,
            platforms = listOf(
                CryptoPlatformInsightResponse(
                    platformId = UUID.fromString("3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60"),
                    platformName = "BINANCE",
                    quantity = BigDecimal("2.5"),
                    balances = CryptoInsightsBalanceResponse(BigDecimal("8750")),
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
                  "usd": "3500",
                  "btc": "0.0875"
                }
              },
              "quantity": "2.5",
              "balances": {
                "usd": "8750"
              },
              "topPlatformsLimit": 10,
              "platforms": [
                {
                  "platformId": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                  "platformName": "BINANCE",
                  "quantity": "2.5",
                  "balances": {
                    "usd": "8750"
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
            balances = PlatformInsightsBalanceResponse(BigDecimal("7000")),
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
                "usd": "7000"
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
            balances = PlatformInsightsBalanceResponse(BigDecimal.ZERO),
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
                "usd": "0"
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
