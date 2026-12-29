package com.distasilucas.cryptobalancetracker.config

import com.distasilucas.cryptobalancetracker.constants.ALL_CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.ASSET_ALLOCATION_CACHE
import com.distasilucas.cryptobalancetracker.constants.BALANCE_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.BTC_DATE_BALANCE_RANGE_CACHE
import com.distasilucas.cryptobalancetracker.constants.CEX_PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_CHANGES_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTOS_BY_IDS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_BY_IDS_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.constants.DATE_BALANCE_RANGE_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_DISTRIBUTION_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.INSIGHTS_SUMMARY_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_24H_GAINER_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_24H_PERFORMERS_CACHE
import com.distasilucas.cryptobalancetracker.constants.TOP_CRYPTOS_CACHE
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.TopPerformers24hResponse
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHoldings
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.AssetAllocationResponse
import com.distasilucas.cryptobalancetracker.model.response.BalanceSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangesResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBtcBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformsBalanceInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptosResponse
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.cache.RedisCacheConfiguration
import org.springframework.data.redis.cache.RedisCacheManager
import org.springframework.data.redis.cache.RedisCacheWriter
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.serializer.JacksonJsonRedisSerializer
import org.springframework.data.redis.serializer.RedisSerializationContext
import org.springframework.data.redis.serializer.StringRedisSerializer
import tools.jackson.core.type.TypeReference
import tools.jackson.databind.ObjectMapper
import java.time.Duration

@EnableCaching
@Configuration
@ConditionalOnProperty(
    prefix = "app.redis",
    name = ["enabled"],
    havingValue = "true"
)
class RedisCacheConfig {

    @Bean
    fun cacheManager(connectionFactory: RedisConnectionFactory, objectMapper: ObjectMapper): CacheManager =
        RedisCacheManager.builder()
            .cacheWriter(
                RedisCacheWriter.create(
                    connectionFactory,
                    RedisCacheWriter.RedisCacheWriterConfigurer::immediateWrites
                )
            )
            .withInitialCacheConfigurations(cachesConfig(objectMapper))
            .disableCreateOnMissingCache()
            .build()

    private fun cachesConfig(objectMapper: ObjectMapper): Map<String, RedisCacheConfiguration> = mapOf(
        PLATFORM_BY_ID_CACHE to cacheConfig<PlatformEntity>(objectMapper, Duration.ofMinutes(30)),
        CEX_PLATFORM_BY_ID_CACHE to cacheConfig<PlatformEntity>(objectMapper, Duration.ofMinutes(30)),
        PLATFORMS_CACHE to cacheConfig<List<PlatformEntity>>(objectMapper, Duration.ofHours(3)),
        CRYPTO_BY_ID_CACHE to cacheConfig<CryptoResponse>(objectMapper),
        CRYPTO_BY_IDS_CACHE to cacheConfig<CryptoResponse>(objectMapper),
        CRYPTOS_BY_IDS_CACHE to cacheConfig<List<CryptoResponse>>(objectMapper),
        TOP_24H_GAINER_CACHE to cacheConfig<CryptoResponse>(objectMapper),
        TOP_24H_PERFORMERS_CACHE to cacheConfig<TopPerformers24hResponse>(objectMapper, Duration.ofSeconds(150)),
        CRYPTO_TRANSACTION_HOLDINGS_CACHE to cacheConfig<CryptoTransactionHoldings>(
            objectMapper,
            Duration.ofMinutes(5)
        ),
        CRYPTO_INSIGHTS_CACHE to cacheConfig<CryptoInsightsResponse>(objectMapper, Duration.ofSeconds(210)),
        ALL_CRYPTO_INSIGHTS_CACHE to cacheConfig<AllCryptoInsightsResponse>(objectMapper, Duration.ofSeconds(210)),
        ASSET_ALLOCATION_CACHE to cacheConfig<AssetAllocationResponse>(objectMapper, Duration.ofSeconds(210)),
        CRYPTO_DISTRIBUTION_CACHE to cacheConfig<CryptoDistributionResponse>(objectMapper, Duration.ofSeconds(210)),
        PLATFORM_INSIGHTS_CACHE to cacheConfig<PlatformInsightsResponse>(objectMapper, Duration.ofSeconds(210)),
        PLATFORM_DISTRIBUTION_CACHE to cacheConfig<PlatformDistributionResponse>(objectMapper, Duration.ofSeconds(210)),
        PLATFORMS_BALANCE_INSIGHTS_CACHE to cacheConfig<PlatformsBalanceInsightsResponse>(
            objectMapper,
            Duration.ofSeconds(210),
        ),
        TOP_CRYPTOS_CACHE to cacheConfig<TopCryptosResponse>(objectMapper, Duration.ofSeconds(210)),
        CRYPTO_CHANGES_CACHE to cacheConfig<CryptoChangesResponse>(objectMapper, Duration.ofSeconds(210)),
        BALANCE_SUMMARY_CACHE to cacheConfig<BalanceSummaryResponse>(objectMapper, Duration.ofMinutes(5)),
        INSIGHTS_SUMMARY_CACHE to cacheConfig<InsightsSummaryResponse>(objectMapper, Duration.ofSeconds(210)),
        DATE_BALANCE_RANGE_CACHE to cacheConfig<HistoricalBalanceResponse>(objectMapper, Duration.ofMinutes(5)),
        BTC_DATE_BALANCE_RANGE_CACHE to cacheConfig<HistoricalBtcBalanceResponse>(objectMapper, Duration.ofMinutes(5)),
    )

    private inline fun <reified T : Any> cacheConfig(
        objectMapper: ObjectMapper,
        ttl: Duration = Duration.ofMinutes(3),
    ): RedisCacheConfiguration {
        val javaType = objectMapper.typeFactory.constructType(object : TypeReference<T>() {})
        val serializer = JacksonJsonRedisSerializer<T>(objectMapper, javaType)

        return RedisCacheConfiguration.defaultCacheConfig()
            .disableCachingNullValues()
            .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer))
            .entryTtl(ttl)
    }
}
