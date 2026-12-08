package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoRequest
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.TopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.service.external.CryptoServiceClient
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class CryptoService(
    private val cryptoServiceClient: CryptoServiceClient,
) {

    fun retrieveCryptoByIds(coingeckoId: String, coinMarketCapId: Long): CryptoResponse =
        cryptoServiceClient.retrieveCryptoByIds(coingeckoId, coinMarketCapId)

    fun retrieveCryptoById(coingeckoId: String) = retrieveStoredCryptoOrThrow(coingeckoId)

    fun retrieveAllByIds(ids: Set<String>): List<CryptoResponse> =
        cryptoServiceClient.retrieveAllByIds(ids)

    fun retrieveTopPerformers24h(ids: Set<String>): TopPerformers24hResponse =
        cryptoServiceClient.retrieveTopPerformers24h(ids)

    fun saveCrypto(coingeckoId: String, coinMarketCapId: Long) {
        val cryptoRequest = CryptoRequest(coingeckoId, coinMarketCapId)
        cryptoServiceClient.saveCrypto(cryptoRequest)
    }

    fun validateIsStablecoin(coingeckoId: String) {
        val crypto = retrieveStoredCryptoOrThrow(coingeckoId)

        if (!crypto.stablecoin) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Crypto with id '$coingeckoId' is not a stablecoin")
        }
    }

    fun validateIsNotStablecoin(coingeckoId: String) {
        val crypto = retrieveStoredCryptoOrThrow(coingeckoId)

        if (crypto.stablecoin) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Crypto with id '$coingeckoId' is a stablecoin")
        }
    }

    // TODO - instead of throwing an exception, query the crypto, save in the database, then we can clean
    // orphan cryptos with a scheduler
    private fun retrieveStoredCryptoOrThrow(coingeckoId: String): CryptoResponse =
        cryptoServiceClient.retrieveCrypto(coingeckoId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Crypto with id '$coingeckoId' not found")
}
