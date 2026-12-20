package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.math.RoundingMode

internal data class CryptoPricingResult(
    val cryptosById: Map<String, CryptoResponse>,
    val usdPricesByCryptoId: Map<String, BigDecimal>,
    val unpricedCryptoIds: Set<String>,
)

@Service
class CryptoInsightsSupport(
    private val cryptoService: CryptoService,
) {

    private val log = KotlinLogging.logger("CryptoInsightsSupport")

    internal fun positiveHoldings(holdings: List<CryptoHoldingEntity>, context: String): List<CryptoHoldingEntity> {
        val [positiveHoldings, ignoredHoldings] = holdings.partition { it.holding > BigDecimal.ZERO }

        ignoredHoldings.forEach { holding ->
            log.warn {
                "Ignoring non-positive holding id=${holding.id} coingeckoId=${holding.coinGeckoId} " +
                        "quantity=${holding.holding} during $context"
            }
        }

        return positiveHoldings
    }

    internal fun retrieveCryptoPricing(
        coingeckoIds: Set<String>,
        context: String,
    ): CryptoPricingResult {
        val cryptosById = cryptoService.retrieveAllByIds(coingeckoIds)
            .associateBy(CryptoResponse::coingeckoId)

        val usdPricesByCryptoId = mutableMapOf<String, BigDecimal>()
        val unpricedCryptoIds = mutableSetOf<String>()

        coingeckoIds.forEach { coingeckoId ->
            val crypto = cryptosById[coingeckoId]
                ?: run {
                    log.warn {
                        "Crypto with coingeckoId=$coingeckoId was not found in ld-crypto-service; " +
                                "returning partial $context"
                    }
                    unpricedCryptoIds += coingeckoId
                    return@forEach
                }

            val usdPrice = crypto.price.usd.takeIf { it > BigDecimal.ZERO }
            if (usdPrice == null) {
                log.warn {
                    "USD price '${crypto.price.usd}' is not positive for coingeckoId=$coingeckoId; " +
                            "returning partial $context"
                }
                unpricedCryptoIds += coingeckoId
            } else {
                usdPricesByCryptoId[coingeckoId] = usdPrice
            }
        }

        return CryptoPricingResult(cryptosById, usdPricesByCryptoId, unpricedCryptoIds)
    }

    internal fun valuationMetadata(unpricedCryptoCount: Int): CryptoInsightsValuationResponse? =
        if (unpricedCryptoCount == 0) {
            null
        } else {
            CryptoInsightsValuationResponse(false, unpricedCryptoCount)
        }

    internal fun calculateAllocationPercentage(totalBalance: BigDecimal, allocatedBalance: BigDecimal): Double =
        allocatedBalance
            .multiply(BigDecimal("100"))
            .divide(totalBalance, 2, RoundingMode.HALF_UP)
            .toDouble()
}
