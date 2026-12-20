package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsValuationResponse
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import java.math.RoundingMode

internal fun createCryptoInsightsSupportMock(cryptoServiceMock: CryptoService): CryptoInsightsSupport {
    val cryptoInsightsSupportMock = mockk<CryptoInsightsSupport>()

    every { cryptoInsightsSupportMock.positiveHoldings(any(), any()) } answers {
        firstArg<List<CryptoHoldingEntity>>().filter { it.holding > BigDecimal.ZERO }
    }
    every { cryptoInsightsSupportMock.retrieveCryptoPricing(any(), any()) } answers {
        val coingeckoIds = firstArg<Set<String>>()
        val cryptosById = cryptoServiceMock.retrieveAllByIds(coingeckoIds)
            .associateBy(CryptoResponse::coingeckoId)
        val usdPricesByCryptoId = coingeckoIds.mapNotNull { coingeckoId ->
            cryptosById[coingeckoId]?.price?.usd
                ?.takeIf { it > BigDecimal.ZERO }
                ?.let { coingeckoId to it }
        }.toMap()

        CryptoPricingResult(
            cryptosById = cryptosById,
            usdPricesByCryptoId = usdPricesByCryptoId,
            unpricedCryptoIds = coingeckoIds - usdPricesByCryptoId.keys,
        )
    }
    every { cryptoInsightsSupportMock.valuationMetadata(any()) } answers {
        firstArg<Int>().takeIf { it > 0 }?.let { CryptoInsightsValuationResponse(false, it) }
    }
    every {
        cryptoInsightsSupportMock.calculateAllocationPercentage(any(), any())
    } answers {
        calculateAllocationPercentage(firstArg(), secondArg())
    }

    return cryptoInsightsSupportMock
}

private fun calculateAllocationPercentage(totalBalance: BigDecimal, allocatedBalance: BigDecimal): Double =
    allocatedBalance.multiply(BigDecimal("100"))
        .divide(totalBalance, 2, RoundingMode.HALF_UP)
        .toDouble()
