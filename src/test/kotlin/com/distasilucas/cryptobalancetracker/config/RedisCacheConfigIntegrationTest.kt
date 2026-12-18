package com.distasilucas.cryptobalancetracker.config

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.constants.BALANCE_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.INSIGHTS_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.ALL_CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CEX_PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_CHANGES_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_BY_IDS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTOS_BY_IDS_CACHE
import com.distasilucas.cryptobalancetracker.constants.DATE_BALANCE_RANGE_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_24H_GAINER_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_24H_PERFORMERS_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_CRYPTOS_CACHE
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryBalancesResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryChange24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.response.SummaryTotalBalanceResponse
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import java.math.BigDecimal
import kotlin.test.assertEquals

class RedisCacheConfigIntegrationTest : AbstractIntegrationTest() {

    @Autowired
    private lateinit var cacheManager: CacheManager

    @Test
    fun `spring Redis cache manager exists and all expected caches are registered`() {
        val expected = setOf(
            PLATFORM_BY_ID_CACHE,
            PLATFORMS_CACHE,
            CEX_PLATFORM_BY_ID_CACHE,
            CRYPTO_BY_ID_CACHE,
            CRYPTO_BY_IDS_CACHE,
            CRYPTOS_BY_IDS_CACHE,
            TOP_24H_GAINER_CACHE,
            TOP_24H_PERFORMERS_CACHE,
            CRYPTO_TRANSACTION_HOLDINGS_CACHE,
            CRYPTO_INSIGHTS_CACHE,
            ALL_CRYPTO_INSIGHTS_CACHE,
            CRYPTO_DISTRIBUTION_CACHE,
            PLATFORM_INSIGHTS_CACHE,
            PLATFORM_DISTRIBUTION_CACHE,
            PLATFORMS_BALANCE_INSIGHTS_CACHE,
            TOP_CRYPTOS_CACHE,
            CRYPTO_CHANGES_CACHE,
            BALANCE_SUMMARY_CACHE,
            INSIGHTS_SUMMARY_CACHE,
            DATE_BALANCE_RANGE_CACHE,
        )

        assertThat(cacheManager).isNotNull
        assertEquals(expected, cacheManager.cacheNames)
        assertEquals(expected.size, cacheManager.cacheNames.size)
        assertThat(cacheManager.getCache("UNKNOWN_CACHE")).isNull()
    }

    @Test
    fun `insights summary cache serializes nullable response fields`() {
        val response = InsightsSummaryResponse(
            balances = SummaryBalancesResponse(
                total = SummaryTotalBalanceResponse(usd = BigDecimal.ZERO, btc = null),
                liquidity = BigDecimal.ZERO,
            ),
            change24h = SummaryChange24hResponse(usd = null, btc = null),
            topPerformers24h = SummaryTopPerformers24hResponse(best = null, worst = null),
        )
        val cache = requireNotNull(cacheManager.getCache(INSIGHTS_SUMMARY_CACHE))

        cache.put("empty-portfolio", response)

        assertThat(cache.get("empty-portfolio", InsightsSummaryResponse::class.java))
            .isEqualTo(response)
        cache.evict("empty-portfolio")
    }
}
