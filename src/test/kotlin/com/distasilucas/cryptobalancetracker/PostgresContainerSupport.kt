package com.distasilucas.cryptobalancetracker

import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers

@Testcontainers(disabledWithoutDocker = true)
interface PostgresContainerSupport {

    companion object {
        @JvmField
        @Container
        @ServiceConnection
        val postgres = PostgreSQLContainer("postgres:18-alpine")
    }
}