package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHolding
import com.distasilucas.cryptobalancetracker.model.StablecoinHolding
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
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
    private val cryptoService: CryptoService,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
) {

    private val log = KotlinLogging.logger("CryptoHoldingService")

    @Transactional
    fun upsertStablecoinHolding(command: UpsertStablecoinHoldingCommand): StablecoinHolding {
        val coinGeckoId = command.coinGeckoId
        val coinMarketCapId = command.coinMarketCapId
        val quantity = command.quantity
        val platform = platformService.getPlatformEntityByIdOrThrow(command.platformId)
        val crypto = cryptoService.retrieveCryptoByIds(coinGeckoId, coinMarketCapId)

        if (!crypto.isStablecoin) {
            log.debug {
                "Crypto with coingeckoId=$coinGeckoId and coinMarketCapId=$coinMarketCapId is not a stablecoin. Rejecting upsert"
            }

            throw ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Crypto with coingeckoId '$coinGeckoId' and coinMarketCapId '$coinMarketCapId' is not a stablecoin",
            )
        }

        cryptoHoldingRepository.setHolding(UUID.randomUUID(), coinGeckoId, coinMarketCapId, quantity, platform.id!!)
        cryptoService.saveCrypto(coinGeckoId, coinMarketCapId)

        log.debug {
            "Set stablecoin holding: coinGeckoId=$coinGeckoId coinMarketCapId=$coinMarketCapId " +
                    "platform=${platform.name} holding=$quantity"
        }

        val holding = cryptoHoldingRepository.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform(
            coinGeckoId, coinMarketCapId, platform
        )!!

        return StablecoinHolding(
            id = holding.id!!,
            coinGeckoId = holding.coinGeckoId,
            coinMarketCapId = holding.coinMarketCapId,
            holding = holding.holding,
            platformId = holding.platform.id!!,
        )
    }

    fun getSellableHoldings(platformId: UUID) = getPlatformCryptos(platformId) { !it.isStablecoin }

    fun getStablecoinHoldings(platformId: UUID) = getPlatformCryptos(platformId) { it.isStablecoin }

    private fun getPlatformCryptos(
        platformId: UUID,
        cryptoFilter: (CryptoResponse) -> Boolean,
    ): List<CryptoTransactionHolding> {
        val platform = platformService.getPlatformEntityByIdOrThrow(platformId)
        val holdings = cryptoHoldingRepository.findAllByPlatform(platform).filter { it.holding > BigDecimal.ZERO }

        if (holdings.isEmpty()) {
            return emptyList()
        }

        val cryptosById = cryptoService.retrieveAllByIds(holdings.mapTo(mutableSetOf()) { it.coinGeckoId })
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
                CryptoTransactionHolding(
                    coinGeckoId = holding.coinGeckoId,
                    coinMarketCapId = holding.coinMarketCapId,
                    name = crypto.name,
                    ticker = crypto.symbol,
                    holding = holding.holding,
                    image = crypto.image,
                )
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
