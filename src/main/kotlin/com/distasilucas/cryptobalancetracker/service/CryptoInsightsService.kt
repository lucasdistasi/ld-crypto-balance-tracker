package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode

private const val TOP_CRYPTOS_LIMIT = 10

@Service
class CryptoInsightsService(
    private val cryptoHoldingRepository: CryptoHoldingRepository,
    private val cryptoService: CryptoService,
) {

    private val log = KotlinLogging.logger("CryptoInsightsService")

    fun retrieveTopCryptos(): List<TopCryptoBalanceResponse> {
        log.debug { "Retrieving top $TOP_CRYPTOS_LIMIT cryptos by USD balance" }

        val holdingsByCryptoId = cryptoHoldingRepository.findAll()
            .filter { it.holding > BigDecimal.ZERO }
            .groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return emptyList()
        }

        val cryptosById = cryptoService.retrieveAllByIds(holdingsByCryptoId.keys)
            .associateBy { it.coingeckoId }

        return holdingsByCryptoId.mapNotNull { (coinGeckoId, holdings) ->
            val crypto = cryptosById[coinGeckoId]
            if (crypto == null) {
                log.warn {
                    "Crypto with coingeckoId=$coinGeckoId was not found in ld-crypto-service; " +
                            "excluding it from top cryptos"
                }
                return@mapNotNull null
            }

            val price = crypto.price.toBigDecimalOrNull()
            if (price == null || price <= BigDecimal.ZERO) {
                log.warn {
                    "Invalid USD price '${crypto.price}' for coingeckoId=$coinGeckoId; " +
                            "excluding it from top cryptos"
                }
                return@mapNotNull null
            }

            val quantity = holdings.fold(BigDecimal.ZERO) { total, holding -> total + holding.holding }
            TopCryptoBalanceResponse(
                ticker = crypto.symbol,
                balance = quantity * price,
            )
        }
            .sortedWith(compareByDescending<TopCryptoBalanceResponse> { it.balance }.thenBy { it.ticker })
            .take(TOP_CRYPTOS_LIMIT)
            .map { it.copy(balance = it.balance.setScale(2, RoundingMode.HALF_UP)) }
    }

    fun retrieveCryptoChanges(): List<CryptoChangeResponse> {
        log.debug { "Retrieving 24-hour changes for owned cryptos" }

        val holdingsByCryptoId = cryptoHoldingRepository.findAll()
            .filter { it.holding > BigDecimal.ZERO }
            .groupBy(CryptoHoldingEntity::coinGeckoId)

        if (holdingsByCryptoId.isEmpty()) {
            return emptyList()
        }

        val cryptosById = cryptoService.retrieveAllByIds(holdingsByCryptoId.keys)
            .associateBy { it.coingeckoId }

        return holdingsByCryptoId.keys.mapNotNull { coinGeckoId ->
            val crypto = cryptosById[coinGeckoId]
            if (crypto == null) {
                log.warn {
                    "Crypto with coingeckoId=$coinGeckoId was not found in ld-crypto-service; excluding it from crypto changes"
                }
                return@mapNotNull null
            }

            val price = crypto.price.toBigDecimalOrNull()
            if (price == null || price <= BigDecimal.ZERO) {
                log.warn {
                    "Invalid USD price '${crypto.price}' for coingeckoId=$coinGeckoId; excluding it from crypto changes"
                }
                return@mapNotNull null
            }

            CryptoChangeResponse(
                symbol = crypto.symbol,
                price = price,
                percentageChange = crypto.priceChange.changePercentageIn24h,
            )
        }.sortedWith(
            compareByDescending<CryptoChangeResponse> { it.percentageChange }.thenBy(CryptoChangeResponse::symbol)
        )
    }
}
