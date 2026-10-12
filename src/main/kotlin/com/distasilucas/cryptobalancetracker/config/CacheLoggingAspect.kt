package com.distasilucas.cryptobalancetracker.config

import io.github.oshai.kotlinlogging.KotlinLogging
import org.aspectj.lang.JoinPoint
import org.aspectj.lang.annotation.AfterReturning
import org.aspectj.lang.annotation.Aspect
import org.springframework.stereotype.Component

@Aspect
@Component
class CacheLoggingAspect {

    private val log = KotlinLogging.logger("CacheLoggingAspect")

    @AfterReturning(
        pointcut = "@annotation(org.springframework.cache.annotation.CacheEvict) || @annotation(org.springframework.cache.annotation.Caching)"
    )
    fun logCacheEviction(joinPoint: JoinPoint) {
        log.debug { "Cache eviction completed for ${joinPoint.signature.toShortString()}" }
    }
}
