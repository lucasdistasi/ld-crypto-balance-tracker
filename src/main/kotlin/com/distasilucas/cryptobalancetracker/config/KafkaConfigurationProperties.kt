package com.distasilucas.cryptobalancetracker.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "spring.kafka")
data class KafkaConfigurationProperties(
    val bootstrapServers: String = ""
)
