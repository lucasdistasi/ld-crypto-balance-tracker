package com.distasilucas.cryptobalancetracker.config

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.constants.CEX_PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_BY_ID_CACHE
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import kotlin.test.assertEquals

class RedisCacheConfigIntegrationTest : AbstractIntegrationTest() {

    @Autowired
    private lateinit var cacheManager: CacheManager

    @Test
    fun `spring Redis cache manager exists and all expected caches are registered`() {
        val expected = setOf(PLATFORM_BY_ID_CACHE, CEX_PLATFORM_BY_ID_CACHE)

        assertThat(cacheManager).isNotNull
        assertEquals(expected, cacheManager.cacheNames)
        assertEquals(expected.size, cacheManager.cacheNames.size)
        assertThat(cacheManager.getCache("UNKNOWN_CACHE")).isNull()
    }
}
