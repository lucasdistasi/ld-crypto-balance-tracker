package com.distasilucas.cryptobalancetracker.config

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.cache.CacheManager

class RedisCacheConfigDisabledIntegrationTest {

    private val contextRunner = ApplicationContextRunner()
        .withUserConfiguration(RedisCacheConfig::class.java)
        .withPropertyValues("app.redis.enabled=false")

    @Test
    fun `does not create cache manager when Redis cache is disabled`() {
        contextRunner.run { assertThat(it).doesNotHaveBean(CacheManager::class.java) }
    }
}
