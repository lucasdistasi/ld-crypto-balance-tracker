package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.CryptoInsightsController
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoPriceChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.AssetAllocationItemResponse
import com.distasilucas.cryptobalancetracker.model.response.AssetAllocationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionCryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHistoricalAverageBuySellPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHistoricalPnlResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHistoricalSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightUsdValueResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsDetailedBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsInfoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoPlatformInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoValuationStatus
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptosResponse
import com.distasilucas.cryptobalancetracker.service.CryptoInsightsService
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

private const val TOP_CRYPTOS_ENDPOINT = "/v1/top-cryptos"
private const val CRYPTO_CHANGES_ENDPOINT = "/v1/cryptos/change"
private const val ALL_CRYPTO_INSIGHTS_ENDPOINT = "/v1/insights/cryptos"
private const val CRYPTO_DISTRIBUTION_ENDPOINT = "/v1/insights/cryptos/balances"
private const val ASSET_ALLOCATION_ENDPOINT = "/v1/insights/assets/allocation"
private const val CRYPTO_INSIGHTS_ENDPOINT = "/v1/insights/cryptos/ethereum"

@ExtendWith(SpringExtension::class)
@WebMvcTest(CryptoInsightsController::class)
class CryptoInsightsControllerMvcTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var cryptoInsightsServiceMock: CryptoInsightsService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(cryptoInsightsServiceMock)
        checkUnnecessaryStub(cryptoInsightsServiceMock)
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
            cryptoInsightsServiceMock.retrieveTopCryptos()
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

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveTopCryptos() }
    }

    @Test
    fun `should return empty top crypto envelope with 200`() {
        val expectedJson = """
            {
              "cryptos": []
            }
        """

        every {
            cryptoInsightsServiceMock.retrieveTopCryptos()
        } returns TopCryptosResponse(cryptos = emptyList())

        mockMvc.get(TOP_CRYPTOS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveTopCryptos() }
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
                    historicalSummary = CryptoHistoricalSummaryResponse(
                        averageBuySellPrice = CryptoHistoricalAverageBuySellPriceResponse(
                            BigDecimal("95000.000"),
                            BigDecimal("100000"),
                        ),
                        historicalPnl = CryptoHistoricalPnlResponse(
                            BigDecimal("500.00"),
                            BigDecimal("5"),
                            BigDecimal("1000"),
                            BigDecimal("10.00"),
                        ),
                    ),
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
                    historicalSummary = null,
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
                  },
                  "historicalSummary": {
                    "averageBuySellPrice": {
                      "averageBuyPrice": "95000",
                      "averageSellPrice": "100000"
                    },
                    "historicalPnl": {
                      "realizedNet": "500",
                      "realizedPct": "5",
                      "unrealizedNet": "1000",
                      "unrealizedPct": "10"
                    }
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
                  "historicalSummary": null,
                  "valuationStatus": "UNAVAILABLE"
                }
              ]
            }
        """

        every { cryptoInsightsServiceMock.retrieveAllCryptoInsights() } returns response

        mockMvc.get(ALL_CRYPTO_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveAllCryptoInsights() }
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
                    historicalSummary = null,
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
                  },
                  "historicalSummary": null
                }
              ]
            }
        """

        every { cryptoInsightsServiceMock.retrieveAllCryptoInsights() } returns response

        mockMvc.get(ALL_CRYPTO_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveAllCryptoInsights() }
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

        every { cryptoInsightsServiceMock.retrieveCryptoDistribution() } returns response

        mockMvc.get(CRYPTO_DISTRIBUTION_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveCryptoDistribution() }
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

        every { cryptoInsightsServiceMock.retrieveCryptoDistribution() } returns response

        mockMvc.get(CRYPTO_DISTRIBUTION_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveCryptoDistribution() }
    }

    @Test
    fun `should return asset allocation grouped by type with 200`() {
        val expectedJson = """
            {
              "assets": [
                {
                  "type": "bitcoin",
                  "balanceUsd": "20000",
                  "balanceBtc": "0.2",
                  "allocationPercentage": 66.67
                },
                {
                  "type": "stablecoins",
                  "balanceUsd": "5000",
                  "balanceBtc": "0.05",
                  "allocationPercentage": 16.67
                },
                {
                  "type": "altcoins",
                  "balanceUsd": "5000",
                  "balanceBtc": "0.05",
                  "allocationPercentage": 16.67
                }
              ]
            }
        """

        every {
            cryptoInsightsServiceMock.retrieveAssetAllocation()
        } returns AssetAllocationResponse(
            assets = listOf(
                AssetAllocationItemResponse("bitcoin", BigDecimal("20000"), BigDecimal("0.2"), 66.67),
                AssetAllocationItemResponse("stablecoins", BigDecimal("5000"), BigDecimal("0.05"), 16.67),
                AssetAllocationItemResponse("altcoins", BigDecimal("5000"), BigDecimal("0.05"), 16.67),
            ),
        )

        mockMvc.get(ASSET_ALLOCATION_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveAssetAllocation() }
    }

    @Test
    fun `should return zero for an empty category and null for an unavailable BTC balance with 200`() {
        val expectedJson = """
            {
              "assets": [
                {
                  "type": "bitcoin",
                  "balanceUsd": "10000",
                  "balanceBtc": "0.1",
                  "allocationPercentage": 83.33
                },
                {
                  "type": "stablecoins",
                  "balanceUsd": "0",
                  "balanceBtc": "0",
                  "allocationPercentage": 0.0
                },
                {
                  "type": "altcoins",
                  "balanceUsd": "2000",
                  "balanceBtc": null,
                  "allocationPercentage": 16.67
                }
              ],
              "valuation": {
                "complete": false,
                "unpricedCryptoCount": 1
              }
            }
        """

        every {
            cryptoInsightsServiceMock.retrieveAssetAllocation()
        } returns AssetAllocationResponse(
            assets = listOf(
                AssetAllocationItemResponse("bitcoin", BigDecimal("10000"), BigDecimal("0.1"), 83.33),
                AssetAllocationItemResponse("stablecoins", BigDecimal.ZERO, BigDecimal.ZERO, 0.0),
                AssetAllocationItemResponse("altcoins", BigDecimal("2000"), null, 16.67),
            ),
            valuation = CryptoInsightsValuationResponse(complete = false, unpricedCryptoCount = 1),
        )

        mockMvc.get(ASSET_ALLOCATION_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveAssetAllocation() }
    }

    @Test
    fun `should return null USD allocation and incomplete valuation when USD pricing is unavailable`() {
        val expectedJson = """
            {
              "assets": [
                {
                  "type": "bitcoin",
                  "balanceUsd": "0",
                  "balanceBtc": "0",
                  "allocationPercentage": 0.0
                },
                {
                  "type": "stablecoins",
                  "balanceUsd": "0",
                  "balanceBtc": "0",
                  "allocationPercentage": 0.0
                },
                {
                  "type": "altcoins",
                  "balanceUsd": null,
                  "balanceBtc": "0.05",
                  "allocationPercentage": null
                }
              ],
              "valuation": {
                "complete": false,
                "unpricedCryptoCount": 1
              }
            }
        """

        every {
            cryptoInsightsServiceMock.retrieveAssetAllocation()
        } returns AssetAllocationResponse(
            assets = listOf(
                AssetAllocationItemResponse("bitcoin", BigDecimal.ZERO, BigDecimal.ZERO, 0.0),
                AssetAllocationItemResponse("stablecoins", BigDecimal.ZERO, BigDecimal.ZERO, 0.0),
                AssetAllocationItemResponse("altcoins", null, BigDecimal("0.05"), null),
            ),
            valuation = CryptoInsightsValuationResponse(complete = false, unpricedCryptoCount = 1),
        )

        mockMvc.get(ASSET_ALLOCATION_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveAssetAllocation() }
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
            cryptoInsightsServiceMock.retrieveCryptoChanges()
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

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveCryptoChanges() }
    }

    @Test
    fun `should return empty crypto changes envelope with 200`() {
        val expectedJson = """
            {
              "cryptos": []
            }
        """

        every {
            cryptoInsightsServiceMock.retrieveCryptoChanges()
        } returns CryptoChangesResponse(cryptos = emptyList())

        mockMvc.get(CRYPTO_CHANGES_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveCryptoChanges() }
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
            cryptoInsightsServiceMock.retrieveCryptoChanges()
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

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveCryptoChanges() }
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
            balances = CryptoInsightsDetailedBalanceResponse(
                usd = BigDecimal("8750"),
                btc = BigDecimal("0.21875"),
            ),
            topPlatformsLimit = 10,
            platforms = listOf(
                CryptoPlatformInsightResponse(
                    platformId = UUID.fromString("3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60"),
                    holdingId = UUID.fromString("22fe40f0-8266-4cf5-bc99-0c25bb08f82c"),
                    platformName = "BINANCE",
                    quantity = BigDecimal("2.5"),
                    balances = CryptoInsightsDetailedBalanceResponse(
                        usd = BigDecimal("8750"),
                        btc = BigDecimal("0.21875"),
                    ),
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
                "usd": "8750",
                "btc": "0.21875"
              },
              "topPlatformsLimit": 10,
              "platforms": [
                {
                  "platformId": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                  "holdingId": "22fe40f0-8266-4cf5-bc99-0c25bb08f82c",
                  "platformName": "BINANCE",
                  "quantity": "2.5",
                  "balances": {
                    "usd": "8750",
                    "btc": "0.21875"
                  },
                  "allocationPercentage": 100.0
                }
              ],
              "others": null
            }
        """

        every {
            cryptoInsightsServiceMock.retrieveCryptoInsights("ethereum")
        } returns response

        mockMvc.get(CRYPTO_INSIGHTS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify(exactly = 1) { cryptoInsightsServiceMock.retrieveCryptoInsights("ethereum") }
    }
}
