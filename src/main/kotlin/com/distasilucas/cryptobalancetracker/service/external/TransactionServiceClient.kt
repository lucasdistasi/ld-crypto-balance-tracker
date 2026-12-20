package com.distasilucas.cryptobalancetracker.service.external

import com.distasilucas.cryptobalancetracker.model.external.transaction.CryptoSnapshotRequest
import com.distasilucas.cryptobalancetracker.model.external.transaction.HistoricalCryptoSummaryResponse
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.core.ParameterizedTypeReference
import org.springframework.stereotype.Service
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException

private const val CRYPTO_HISTORICAL_SUMMARY_URI = "/v1/crypto-transactions/metrics/historical-summary"

@Service
class TransactionServiceClient(
    @param:Qualifier("transactionServiceRestClient")
    private val transactionServiceRestClient: RestClient,
) {

    private val log = KotlinLogging.logger("TransactionServiceClient")

    /**
     * Retrieves historical summaries for the supplied crypto snapshots. The service omits
     * cryptos without transactions and returns 204 when there are no summaries.
     */
    fun retrieveHistoricalSummary(
        cryptosById: Map<String, CryptoSnapshotRequest>,
    ): Map<String, HistoricalCryptoSummaryResponse> {
        if (cryptosById.isEmpty()) {
            return emptyMap()
        }

        return try {
            transactionServiceRestClient.post()
                .uri(CRYPTO_HISTORICAL_SUMMARY_URI)
                .body(cryptosById)
                .retrieve()
                .body(object : ParameterizedTypeReference<Map<String, HistoricalCryptoSummaryResponse>>() {})
                ?: emptyMap()
        } catch (exception: RestClientException) {
            log.warn(exception) {
                "Unable to retrieve crypto historical summaries from ld-transaction-service; returning insights without them"
            }
            emptyMap()
        }
    }
}
