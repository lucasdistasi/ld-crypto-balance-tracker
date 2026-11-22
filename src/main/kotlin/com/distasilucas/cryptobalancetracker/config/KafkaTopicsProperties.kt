package com.distasilucas.cryptobalancetracker.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.kafka.topics")
data class KafkaTopicsProperties(
    val saveCryptoTransaction: String = "save-crypto-transaction-topic",
    val deleteCrypto: String = "delete-crypto-topic",
    val deleteCryptos: String = "delete-cryptos-topic",
)
