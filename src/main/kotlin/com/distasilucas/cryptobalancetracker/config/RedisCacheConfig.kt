package com.distasilucas.cryptobalancetracker.config

import com.distasilucas.cryptobalancetracker.constants.CEX_PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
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
        PLATFORM_BY_ID_CACHE to cacheConfig(objectMapper),
        CEX_PLATFORM_BY_ID_CACHE to cacheConfig(objectMapper),
    )

    private fun cacheConfig(objectMapper: ObjectMapper): RedisCacheConfiguration {
        val javaType = objectMapper.typeFactory.constructType(object : TypeReference<PlatformEntity>() {})
        val serializer = JacksonJsonRedisSerializer<PlatformEntity>(objectMapper, javaType)

        return RedisCacheConfiguration.defaultCacheConfig()
            .disableCachingNullValues()
            .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(StringRedisSerializer()))
            .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(serializer))
            .entryTtl(Duration.ofMinutes(30))
    }
}
