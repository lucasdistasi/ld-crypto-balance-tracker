package com.distasilucas.cryptobalancetracker.service.external

import com.distasilucas.cryptobalancetracker.constants.CRYPTO_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_BY_IDS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTOS_BY_IDS_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_24H_GAINER_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_24H_PERFORMERS_CACHE
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoRequest
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.TopPerformers24hResponse
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.cache.annotation.Cacheable
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.client.HttpClientErrorException
import org.springframework.web.client.RestClient
import org.springframework.web.client.body
import org.springframework.web.server.ResponseStatusException
import tools.jackson.databind.ObjectMapper

private const val CRYPTO_SERVICE_URI = "/v1/cryptos"

/** HTTP client for `ld-crypto-service`; all data access goes through its HTTP API. */
@Service
class CryptoServiceClient(
    @param:Qualifier("cryptoServiceRestClient")
    private val cryptoServiceRestClient: RestClient,
    private val objectMapper: ObjectMapper
) {

    private val log = KotlinLogging.logger("CryptoServiceClient")

    /**
     * GET `/v1/cryptos/{id}`. `ld-crypto-service` reads stored crypto data by CoinGecko ID;
     * returns `null` for a 404 or an empty response body.
     */
    @Cacheable(cacheNames = [CRYPTO_BY_ID_CACHE], key = "#id", unless = "#result == null")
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

    /**
     * GET `/v1/cryptos/{coingeckoId}/{coinMarketCapId}`. Checks stored data first, then fetches
     * from `ld-crypto-service`'s aggregators if missing; the fetched crypto is not saved. A 404
     * becomes `ResponseStatusException(NOT_FOUND)`, and an empty response body becomes
     * `ResponseStatusException(BAD_GATEWAY)`.
     */
    @Cacheable(
        cacheNames = [CRYPTO_BY_IDS_CACHE],
        key = "#coingeckoId + ':' + #coinMarketCapId",
        sync = true,
    )
    fun retrieveCryptoByIds(coingeckoId: String, coinMarketCapId: Long): CryptoResponse {
        log.debug { "Retrieving crypto from ld-crypto-service for coingeckoId=$coingeckoId coinMarketCapId=$coinMarketCapId" }

        return try {
            cryptoServiceRestClient.get()
                .uri {
                    it.path("$CRYPTO_SERVICE_URI/{coingeckoId}/{coinMarketCapId}")
                        .build(coingeckoId, coinMarketCapId)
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

    /**
     * GET `/v1/cryptos?ids=...`. Reads stored cryptos matching the CoinGecko IDs; missing IDs are
     * not fetched from aggregators. An empty ID set returns immediately without a request; an empty
     * response body returns an empty list.
     */
    @Cacheable(
        cacheNames = [CRYPTOS_BY_IDS_CACHE],
        key = "#ids.stream().sorted().toList().toString()",
        sync = true,
    )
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

    /**
     * POST `/v1/cryptos`. `ld-crypto-service` fetches and stores the crypto if it is not already
     * stored, and does nothing if it exists. Downstream 400 and 404 errors become
     * `ResponseStatusException`s.
     */
    fun saveCrypto(cryptoRequest: CryptoRequest) {
        log.info { "Saving crypto to ld-crypto-service with CryptoRequest=$cryptoRequest" }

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

    /**
     * GET `/v1/cryptos/top-gainer-24h?ids=...`. Finds the greatest 24-hour percentage gain among
     * the stored CoinGecko IDs. Returns `null` for an empty set or when no match is available.
     */
    @Cacheable(
        cacheNames = [TOP_24H_GAINER_CACHE],
        key = "#ids.stream().sorted().toList().toString()",
        unless = "#result == null",
    )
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

    /**
     * GET `/v1/cryptos/top-performers-24h?ids=...`. Returns the best and worst priced non-stablecoin
     * performers among the stored CoinGecko IDs.
     */
    @Cacheable(
        cacheNames = [TOP_24H_PERFORMERS_CACHE],
        key = "#ids.stream().sorted().toList().toString()",
        sync = true,
    )
    fun retrieveTopPerformers24h(ids: Set<String>): TopPerformers24hResponse {
        log.debug { "Retrieving best and worst 24h performers from ld-crypto-service for ids=$ids" }

        if (ids.isEmpty()) {
            return TopPerformers24hResponse(best = null, worst = null)
        }

        return cryptoServiceRestClient.get()
            .uri {
                val uriBuilder = it.path("/v1/cryptos/top-performers-24h")
                uriBuilder.queryParam("ids", ids.joinToString(","))
                uriBuilder.build()
            }
            .retrieve()
            .body<TopPerformers24hResponse>()
            ?: throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "Unexpected empty response")
    }

    /** Extracts the downstream error detail, falling back to its HTTP status text if unavailable. */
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
