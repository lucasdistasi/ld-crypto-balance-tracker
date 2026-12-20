package com.distasilucas.cryptobalancetracker.service.external

import com.distasilucas.cryptobalancetracker.model.external.transaction.CryptoSnapshotRequest
import com.distasilucas.cryptobalancetracker.model.external.transaction.HistoricalAverageBuySellPriceResponse
import com.distasilucas.cryptobalancetracker.model.external.transaction.HistoricalCryptoSummaryResponse
import com.distasilucas.cryptobalancetracker.model.external.transaction.HistoricalPnlResponse
import io.mockk.Called
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifySequence
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.core.ParameterizedTypeReference
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException

class TransactionServiceClientTest {

    private val restClientMock = mockk<RestClient>()
    private val requestBodySpecMock = mockk<RestClient.RequestBodyUriSpec>()
    private val responseMock = mockk<RestClient.ResponseSpec>()
    private val transactionServiceClient = TransactionServiceClient(restClientMock)

    @Test
    fun `should retrieve historical summaries in one batch request`() {
        val request = mapOf(
            "bitcoin" to CryptoSnapshotRequest(currentPrice = 55000.toBigDecimal(), quantity = 1.toBigDecimal()),
            "ethereum" to CryptoSnapshotRequest(currentPrice = 3500.toBigDecimal(), quantity = 3.toBigDecimal()),
        )
        val requestSlot = slot<Map<String, CryptoSnapshotRequest>>()
        val expectedResponse = mapOf(
            "bitcoin" to HistoricalCryptoSummaryResponse(
                averageBuySellPrice = HistoricalAverageBuySellPriceResponse("50000", "0"),
                historicalPnl = HistoricalPnlResponse("0", "0", "5000", "10"),
            ),
        )

        every { restClientMock.post() } returns requestBodySpecMock
        every {
            requestBodySpecMock.uri("/v1/crypto-transactions/metrics/historical-summary")
        } returns requestBodySpecMock
        every { requestBodySpecMock.body(capture(requestSlot)) } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every {
            responseMock.body(any<ParameterizedTypeReference<Map<String, HistoricalCryptoSummaryResponse>>>())
        } returns expectedResponse

        val result = transactionServiceClient.retrieveHistoricalSummary(request)

        assertThat(requestSlot.captured).isEqualTo(request)
        assertThat(result).isEqualTo(expectedResponse)
        verifySequence {
            restClientMock.post()
            requestBodySpecMock.uri("/v1/crypto-transactions/metrics/historical-summary")
            requestBodySpecMock.body(request)
            requestBodySpecMock.retrieve()
            responseMock.body(any<ParameterizedTypeReference<Map<String, HistoricalCryptoSummaryResponse>>>())
        }
    }

    @Test
    fun `should return no summaries for an empty request without calling transaction service`() {
        assertThat(transactionServiceClient.retrieveHistoricalSummary(emptyMap())).isEmpty()

        verify { restClientMock wasNot Called }
    }

    @Test
    fun `should return no summaries when transaction service responds without a body`() {
        every { restClientMock.post() } returns requestBodySpecMock
        every {
            requestBodySpecMock.uri("/v1/crypto-transactions/metrics/historical-summary")
        } returns requestBodySpecMock
        every {
            requestBodySpecMock.body(any<Map<String, CryptoSnapshotRequest>>())
        } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every {
            responseMock.body(any<ParameterizedTypeReference<Map<String, HistoricalCryptoSummaryResponse>>>())
        } returns null

        val result = transactionServiceClient.retrieveHistoricalSummary(
            mapOf("bitcoin" to CryptoSnapshotRequest(55000.toBigDecimal(), 1.toBigDecimal())),
        )

        assertThat(result).isEmpty()
    }

    @Test
    fun `should return no summaries when transaction service is unavailable`() {
        every { restClientMock.post() } returns requestBodySpecMock
        every {
            requestBodySpecMock.uri("/v1/crypto-transactions/metrics/historical-summary")
        } returns requestBodySpecMock
        every {
            requestBodySpecMock.body(any<Map<String, CryptoSnapshotRequest>>())
        } returns requestBodySpecMock
        every { requestBodySpecMock.retrieve() } returns responseMock
        every {
            responseMock.body(any<ParameterizedTypeReference<Map<String, HistoricalCryptoSummaryResponse>>>())
        } throws RestClientException("Service unavailable")

        val result = transactionServiceClient.retrieveHistoricalSummary(
            mapOf("bitcoin" to CryptoSnapshotRequest(55000.toBigDecimal(), 1.toBigDecimal())),
        )

        assertThat(result).isEmpty()
    }
}
