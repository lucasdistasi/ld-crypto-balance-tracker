package com.distasilucas.cryptobalancetracker.config

import org.apache.kafka.clients.admin.NewTopic
import org.apache.kafka.clients.producer.ProducerConfig
import org.apache.kafka.common.serialization.StringSerializer
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.kafka.config.TopicBuilder
import org.springframework.kafka.core.DefaultKafkaProducerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.core.ProducerFactory

@Configuration
class KafkaProducerConfig(
    private val kafkaConfigurationProperties: KafkaConfigurationProperties,
    private val kafkaTopicsProperties: KafkaTopicsProperties,
) {

    @Bean
    fun kafkaProducerFactory(): ProducerFactory<String, String> {
        val configProps = mapOf(
            ProducerConfig.BOOTSTRAP_SERVERS_CONFIG to kafkaConfigurationProperties.bootstrapServers,
            ProducerConfig.ACKS_CONFIG to "all",
            ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG to true,
            ProducerConfig.RETRIES_CONFIG to 10,
            ProducerConfig.COMPRESSION_TYPE_CONFIG to "zstd",
            ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG to 120_000,
            ProducerConfig.CLIENT_ID_CONFIG to "ld-crypto-balance-tracker-producer"
        )

        return DefaultKafkaProducerFactory(
            configProps,
            StringSerializer(),
            StringSerializer()
        )
    }

    @Bean
    fun kafkaTemplate(kafkaProducerFactory: ProducerFactory<String, String>): KafkaTemplate<String, String> =
        KafkaTemplate(kafkaProducerFactory)

    @Bean
    fun deleteCryptoTopic(): NewTopic =
        TopicBuilder.name(kafkaTopicsProperties.deleteCrypto)
            .partitions(3)
            .replicas(1)
            .build()

    @Bean
    fun deleteCryptosTopic(): NewTopic =
        TopicBuilder.name(kafkaTopicsProperties.deleteCryptos)
            .partitions(3)
            .replicas(1)
            .build()
}
