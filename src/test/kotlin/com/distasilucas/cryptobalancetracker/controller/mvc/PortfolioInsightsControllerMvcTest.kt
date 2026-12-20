package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.PortfolioInsightsController
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsPriceResponse
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryBalancesResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryChange24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryCurrencyChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryPercentageChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformerResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTotalBalanceResponse
import com.distasilucas.cryptobalancetracker.service.PortfolioInsightsService
import com.ninjasquad.springmockk.MockkBean
import io.mockk.checkUnnecessaryStub
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.verify
import java.math.BigDecimal
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

private const val INSIGHTS_SUMMARY_ENDPOINT = "/v1/insights"

@ExtendWith(SpringExtension::class)
@WebMvcTest(PortfolioInsightsController::class)
class PortfolioInsightsControllerMvcTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var portfolioInsightsServiceMock: PortfolioInsightsService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(portfolioInsightsServiceMock)
        checkUnnecessaryStub(portfolioInsightsServiceMock)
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

        every { portfolioInsightsServiceMock.retrieveInsightsSummary() } returns response

        mockMvc.get(INSIGHTS_SUMMARY_ENDPOINT).andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify(exactly = 1) { portfolioInsightsServiceMock.retrieveInsightsSummary() }
    }
}
