package com.distasilucas.cryptobalancetracker.config

import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoTransaction
import org.apache.kafka.clients.admin.NewTopic
import org.apache.kafka.clients.producer.ProducerConfig
import org.apache.kafka.common.serialization.StringSerializer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder
import org.springframework.kafka.core.DefaultKafkaProducerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.core.ProducerFactory
import org.springframework.kafka.support.serializer.JacksonJsonSerializer

const val CRYPTO_TRANSACTIONS_TOPIC = "crypto-transactions"

@Configuration
class CryptoTransactionProducerConfig(
    private val kafkaConfigurationProperties: KafkaConfigurationProperties
) {

    @Bean
    fun cryptoTransactionProducerFactory(): ProducerFactory<String, CryptoTransaction> {
        val configProps = mapOf(
            ProducerConfig.BOOTSTRAP_SERVERS_CONFIG to kafkaConfigurationProperties.bootstrapServers,
            ProducerConfig.ACKS_CONFIG to "all",
            ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG to true,
            ProducerConfig.RETRIES_CONFIG to 10,
            ProducerConfig.COMPRESSION_TYPE_CONFIG to "zstd",
            ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG to 120_000,
            ProducerConfig.CLIENT_ID_CONFIG to "ld-crypto-balance-tracker-crypto-transaction-producer"
        )

        return DefaultKafkaProducerFactory(
            configProps,
            StringSerializer(),
            JacksonJsonSerializer()
        )
    }

    @Bean
    fun cryptoTransactionKafkaTemplate(
        cryptoTransactionProducerFactory: ProducerFactory<String, CryptoTransaction>
    ): KafkaTemplate<String, CryptoTransaction> =
        KafkaTemplate(cryptoTransactionProducerFactory)

    @Bean
    fun cryptoTransactionsTopic(): NewTopic =
        TopicBuilder.name(CRYPTO_TRANSACTIONS_TOPIC)
            .partitions(3)
            .replicas(1)
            .build()
}
