package com.distasilucas.cryptobalancetracker.config

import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.common.serialization.StringDeserializer
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.kafka.core.DefaultKafkaConsumerFactory
import org.springframework.kafka.core.KafkaTemplate
import org.springframework.kafka.listener.ContainerProperties
import org.springframework.kafka.listener.KafkaMessageListenerContainer
import org.springframework.kafka.listener.MessageListener
import org.springframework.kafka.test.EmbeddedKafkaBroker
import org.springframework.kafka.test.context.EmbeddedKafka
import org.springframework.kafka.test.utils.ContainerTestUtils
import org.springframework.test.context.TestPropertySource
import java.util.concurrent.BlockingQueue
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

private const val DELETE_CRYPTO_TOPIC = "delete-crypto-topic"
private const val DELETE_CRYPTOS_TOPIC = "delete-cryptos-topic"

@SpringBootTest(classes = [KafkaProducerConfig::class, AppConfig::class])
@EmbeddedKafka(
    partitions = 1,
    topics = [DELETE_CRYPTO_TOPIC, DELETE_CRYPTOS_TOPIC]
)
@TestPropertySource(
    properties = [
        "spring.kafka.bootstrap-servers=\${spring.embedded.kafka.brokers}",
        "app.kafka.topics.delete-crypto=$DELETE_CRYPTO_TOPIC",
        "app.kafka.topics.delete-cryptos=$DELETE_CRYPTOS_TOPIC"
    ]
)
class KafkaProducerConfigIntegrationTest {

    @Autowired
    private lateinit var embeddedKafkaBroker: EmbeddedKafkaBroker

    @Autowired
    private lateinit var kafkaTemplate: KafkaTemplate<String, String>

    private lateinit var container: KafkaMessageListenerContainer<String, String>
    private lateinit var records: BlockingQueue<String>

    @BeforeEach
    fun setUp() {
        records = LinkedBlockingQueue()

        val consumerProps = mapOf<String, Any>(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG to embeddedKafkaBroker.brokersAsString,
            ConsumerConfig.GROUP_ID_CONFIG to "test-group",
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG to "earliest"
        )

        val consumerFactory = DefaultKafkaConsumerFactory(
            consumerProps,
            StringDeserializer(),
            StringDeserializer()
        )

        val messageListener = MessageListener<String, String> { record ->
            records.add(record.value())
        }

        val containerProperties = ContainerProperties(DELETE_CRYPTO_TOPIC).apply {
            setMessageListener(messageListener)
        }

        container = KafkaMessageListenerContainer(consumerFactory, containerProperties)
        container.start()

        ContainerTestUtils.waitForAssignment(container, embeddedKafkaBroker.partitionsPerTopic)
    }

    @AfterEach
    fun tearDown() {
        container.stop()
    }

    @Test
    fun `should send and receive a delete crypto message to Kafka`() {
        kafkaTemplate.send(DELETE_CRYPTO_TOPIC, "BITCOIN")

        val receivedMessage = records.poll(10, TimeUnit.SECONDS)

        assertThat(receivedMessage).isNotNull
        assertThat(receivedMessage).isEqualTo("BITCOIN")
    }

    @Test
    fun `should send and receive a bulk delete cryptos message to Kafka`() {
        val consumerProps = mapOf<String, Any>(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG to embeddedKafkaBroker.brokersAsString,
            ConsumerConfig.GROUP_ID_CONFIG to "test-group-bulk",
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG to "earliest"
        )

        val consumerFactory = DefaultKafkaConsumerFactory(
            consumerProps,
            StringDeserializer(),
            StringDeserializer()
        )

        val bulkRecords: BlockingQueue<String> = LinkedBlockingQueue()
        val bulkContainer = KafkaMessageListenerContainer(
            consumerFactory,
            ContainerProperties(DELETE_CRYPTOS_TOPIC).apply {
                setMessageListener(MessageListener<String, String> { record -> bulkRecords.add(record.value()) })
            }
        )
        bulkContainer.start()

        try {
            ContainerTestUtils.waitForAssignment(bulkContainer, embeddedKafkaBroker.partitionsPerTopic)

            kafkaTemplate.send(DELETE_CRYPTOS_TOPIC, """["BITCOIN","ETHEREUM"]""")

            val receivedMessage = bulkRecords.poll(10, TimeUnit.SECONDS)

            assertThat(receivedMessage).isNotNull
            assertThat(receivedMessage).isEqualTo("""["BITCOIN","ETHEREUM"]""")
        } finally {
            bulkContainer.stop()
        }
    }
}
