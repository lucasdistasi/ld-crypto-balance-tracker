package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.model.CryptoHolding
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoRequest
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.service.external.CryptoServiceClient
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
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

    fun getSellableHoldings(platformId: UUID) = getPlatformCryptos(platformId) { !it.isStablecoin }

    fun getStablecoinHoldings(platformId: UUID) = getPlatformCryptos(platformId) { it.isStablecoin }

    private fun getPlatformCryptos(
        platformId: UUID,
        cryptoFilter: (CryptoResponse) -> Boolean,
    ): List<CryptoHolding> {
        val platform = platformService.getPlatformEntityByIdOrThrow(platformId)
        val holdings = cryptoHoldingRepository.findAllByPlatform(platform).filter { it.holding > BigDecimal.ZERO }

        if (holdings.isEmpty()) {
            return emptyList()
        }

        val cryptosById = cryptoServiceClient.retrieveAllByIds(holdings.mapTo(mutableSetOf()) { it.coinGeckoId })
            .associateBy { it.coingeckoId }

        return holdings.mapNotNull { holding ->
            val crypto = cryptosById[holding.coinGeckoId]

            if (crypto == null) {
                log.warn {
                    "Crypto with coingeckoId=${holding.coinGeckoId} and coinMarketCapId=${holding.coinMarketCapId} " +
                            "not found in ld-crypto-service; excluding holding from platform=${platform.name}"
                }
                null
            } else if (cryptoFilter(crypto)) {
                CryptoHolding(name = crypto.name, ticker = crypto.symbol)
            } else {
                log.debug {
                    "Excluding crypto=${crypto.name} (${crypto.symbol}) from platform=${platform.name}: " +
                        "isStablecoin=${crypto.isStablecoin} does not match the requested holding filter"
                }
                null
            }
        }
    }
}
