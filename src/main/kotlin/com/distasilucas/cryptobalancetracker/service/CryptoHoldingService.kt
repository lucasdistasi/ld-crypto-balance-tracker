package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoRequest
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.service.external.CryptoServiceClient
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
class CryptoHoldingService(
    private val platformService: PlatformService,
    private val cryptoServiceClient: CryptoServiceClient,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
) {

    private val log = KotlinLogging.logger("CryptoHoldingService")

    @Transactional
    fun upsertStablecoinHolding(request: StablecoinHoldingRequest): CryptoHoldingEntity {
        val coinGeckoId = request.coinGeckoId!!
        val coinMarketCapId = request.coinMarketCapId!!
        val quantity = request.quantity!!
        val platform = platformService.getPlatformEntityByIdOrThrow(request.platformId!!)
        val crypto = cryptoServiceClient.retrieveCryptoByIds(coinGeckoId, coinMarketCapId)

        if (!crypto.isStablecoin) {
            log.debug {
                "Crypto with coingeckoId=$coinGeckoId and coinMarketCapId=$coinMarketCapId is not a stablecoin. Rejecting upsert"
            }

            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Crypto with coingeckoId '$coinGeckoId' and coinMarketCapId '$coinMarketCapId' is not a stablecoin",
            )
        }

        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), coinGeckoId, coinMarketCapId, quantity, platform.id!!)
        cryptoServiceClient.saveCrypto(CryptoRequest(coinGeckoId, coinMarketCapId.toInt()))

        log.debug {
            "Upserted stablecoin holding: coinGeckoId=$coinGeckoId coinMarketCapId=$coinMarketCapId platform=${platform.name} +$quantity"
        }

        return cryptoHoldingRepository.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform(
            coinGeckoId, coinMarketCapId, platform
        )!!
    }
}
