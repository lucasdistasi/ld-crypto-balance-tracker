package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.CryptoInsightsController
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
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

private const val TOP_CRYPTOS_ENDPOINT = "/v1/top-cryptos"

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
    fun `should return top cryptos with 200`() {
        val expectedJson = """
            [
              {
                "ticker": "BTC",
                "balance":1000.00
              },
              {
                "ticker":"ETH",
                "balance":750.00
              }
            ]
        """

        every {
            cryptoInsightsService.retrieveTopCryptos()
        } returns listOf(
            TopCryptoBalanceResponse("BTC", BigDecimal("1000.00")),
            TopCryptoBalanceResponse("ETH", BigDecimal("750.00")),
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
    fun `should return no content when there are no top cryptos`() {
        every { cryptoInsightsService.retrieveTopCryptos() } returns emptyList()

        mockMvc.get(TOP_CRYPTOS_ENDPOINT).andExpect {
            status { isNoContent() }
        }

        verify(exactly = 1) { cryptoInsightsService.retrieveTopCryptos() }
    }
}
