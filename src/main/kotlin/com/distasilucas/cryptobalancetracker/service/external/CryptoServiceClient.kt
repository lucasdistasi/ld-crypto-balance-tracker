package com.distasilucas.cryptobalancetracker.service.external

import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoRequest
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.body
import org.springframework.web.server.ResponseStatusException
import tools.jackson.databind.ObjectMapper

private const val CRYPTO_SERVICE_URI = "/v1/cryptos"

@Service
class CryptoServiceClient(
    private val cryptoServiceRestClient: RestClient,
    private val objectMapper: ObjectMapper
) {

    private val log = KotlinLogging.logger("CryptoServiceClient")

    fun retrieveCrypto(id: String): CryptoResponse? {
        log.debug { "Retrieving crypto from ld-crypto-service with id=$id" }

        return try {
            cryptoServiceRestClient.get()
                .uri("/v1/cryptos/{id}", id)
                .retrieve()
                .body<CryptoResponse>()
        } catch (e: HttpClientErrorException) {
            if (e.statusCode == HttpStatus.NOT_FOUND) {
                log.info { "Crypto with id $id not found in ld-crypto-service" }
                null
            } else {
                throw e
            }
        }
    }

    fun retrieveCryptoByIds(coingeckoId: String, coinMarketCapId: Long): CryptoResponse {
        log.debug { "Retrieving crypto from ld-crypto-service for coingeckoId=$coingeckoId coinMarketCapId=$coinMarketCapId" }

        return try {
            cryptoServiceRestClient.get()
                .uri {
                    val builder = it.path(CRYPTO_SERVICE_URI)
                    builder.queryParam("coingeckoId", coingeckoId)
                    builder.queryParam("coinMarketCapId", coinMarketCapId)
                    builder.build()
                }
                .retrieve()
                .body<CryptoResponse>() ?: throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unexpected empty response")
        } catch (e: HttpClientErrorException) {
            if (e.statusCode == HttpStatus.NOT_FOUND) {
                log.info { "Crypto with coingeckoId=$coingeckoId coinMarketCapId=$coinMarketCapId not found in ld-crypto-service" }

                throw ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Crypto with coingeckoId '$coingeckoId' and coinMarketCapId '$coinMarketCapId' not found",
                )
            } else {
                throw e
            }
        }
    }

    fun retrieveAllByIds(ids: Set<String>): List<CryptoResponse> {
        log.debug { "Retrieving cryptos from ld-crypto-service for ids=$ids" }

        if (ids.isEmpty()) {
            return emptyList()
        }

        return cryptoServiceRestClient.get()
            .uri {
                val uriBuilder = it.path(CRYPTO_SERVICE_URI)
                uriBuilder.queryParam("ids", ids.joinToString(","))
                uriBuilder.build()
            }
            .retrieve()
            .body(object : ParameterizedTypeReference<List<CryptoResponse>>() {})
            ?: emptyList()
    }

    fun saveCrypto(cryptoRequest: CryptoRequest) {
        log.info { "Saving crypto to ld-crypto-service with coingeckoId=${cryptoRequest.coingeckoId}" }

        try {
            cryptoServiceRestClient.post()
                .uri(CRYPTO_SERVICE_URI)
                .body(cryptoRequest)
                .retrieve()
                .toBodilessEntity()
        } catch (e: HttpClientErrorException) {
            when (e.statusCode) {
                HttpStatus.NOT_FOUND -> throw ResponseStatusException(HttpStatus.NOT_FOUND, extractDetail(e))
                HttpStatus.BAD_REQUEST -> throw ResponseStatusException(HttpStatus.BAD_REQUEST, extractDetail(e))
                else -> throw e
            }
        }
    }

    fun retrieveTop24hGainer(ids: Set<String>): CryptoResponse? {
        log.debug { "Retrieving top 24h gainer from ld-crypto-service for ids=$ids" }

        if (ids.isEmpty()) {
            return null
        }

        return cryptoServiceRestClient.get()
            .uri {
                val uriBuilder = it.path("/v1/cryptos/top-gainer-24h")
                uriBuilder.queryParam("ids", ids.joinToString(","))
                uriBuilder.build()
            }
            .retrieve()
            .body<CryptoResponse>()
    }

    private fun extractDetail(exception: HttpClientErrorException): String {
        val body = exception.responseBodyAsString

        return try {
            objectMapper.readTree(body).get("detail")?.asString() ?: exception.statusText
        } catch (e: Exception) {
            log.warn(e) { "Failed to parse downstream error body" }
            exception.statusText
        }
    }
}
