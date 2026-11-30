package com.distasilucas.cryptobalancetracker.config

import net.javacrumbs.shedlock.core.LockProvider
import net.javacrumbs.shedlock.provider.redis.spring.RedisLockProvider
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.scheduling.annotation.EnableScheduling
import java.time.Clock
import java.time.ZoneId

@Configuration
@EnableScheduling
@EnableConfigurationProperties(
    ExternalServicesProperties::class,
    KafkaConfigurationProperties::class,
    KafkaTopicsProperties::class,
)
@EnableSchedulerLock(defaultLockAtMostFor = "10m")
class AppConfig(
    @param:Value("\${app.timezone:UTC}")
    private val timezone: String,
) {

    @Bean
    fun clock(): Clock = Clock.system(ZoneId.of(timezone))

    @ConditionalOnBean(RedisConnectionFactory::class)
    @Bean
    fun lockProvider(redisConnectionFactory: RedisConnectionFactory): LockProvider =
        RedisLockProvider(redisConnectionFactory, "ld-crypto-balance-tracker")
}
