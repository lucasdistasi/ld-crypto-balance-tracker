package com.distasilucas.cryptobalancetracker

import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.testcontainers.containers.GenericContainer
import org.testcontainers.junit.jupiter.Testcontainers

@Testcontainers
interface RedisContainerSupport {

    companion object {

        @JvmField
        val REDIS_CONTAINER: GenericContainer<*> = createAndStart()

        private fun createAndStart(): GenericContainer<*> {
            val container = GenericContainer<Nothing>("redis:8.10.0-alpine")
            container.withExposedPorts(6379)
            container.start()
            return container
        }

        @JvmStatic
        @DynamicPropertySource
        fun redisProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.data.redis.host") { REDIS_CONTAINER.host }
            registry.add("spring.data.redis.port") { REDIS_CONTAINER.getMappedPort(6379) }
        }
    }
}

