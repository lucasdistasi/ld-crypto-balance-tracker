package com.distasilucas.cryptobalancetracker.config

import com.distasilucas.cryptobalancetracker.model.TransactionType
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoFee
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoInfo
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoTransaction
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
import org.springframework.kafka.support.serializer.JacksonJsonDeserializer
import org.springframework.kafka.test.EmbeddedKafkaBroker
import org.springframework.kafka.test.context.EmbeddedKafka
import org.springframework.kafka.test.utils.ContainerTestUtils
import org.springframework.test.context.TestPropertySource
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.concurrent.BlockingQueue
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

@SpringBootTest(classes = [CryptoTransactionProducerConfig::class, AppConfig::class])
@EmbeddedKafka(
    partitions = 1,
    topics = [CRYPTO_TRANSACTIONS_TOPIC]
)
@TestPropertySource(
    properties = [
        "spring.kafka.bootstrap-servers=\${spring.embedded.kafka.brokers}"
    ]
)
class CryptoTransactionProducerConfigIntegrationTest {

    @Autowired
    private lateinit var embeddedKafkaBroker: EmbeddedKafkaBroker

    @Autowired
    private lateinit var cryptoTransactionKafkaTemplate: KafkaTemplate<String, CryptoTransaction>

    private lateinit var container: KafkaMessageListenerContainer<String, CryptoTransaction>
    private lateinit var records: BlockingQueue<CryptoTransaction>

    @BeforeEach
    fun setUp() {
        records = LinkedBlockingQueue()

        val consumerProps = mapOf<String, Any>(
            ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG to embeddedKafkaBroker.brokersAsString,
            ConsumerConfig.GROUP_ID_CONFIG to "test-group",
            ConsumerConfig.AUTO_OFFSET_RESET_CONFIG to "earliest"
        )

        val valueDeserializer = JacksonJsonDeserializer(CryptoTransaction::class.java).apply {
            setUseTypeHeaders(false)
        }

        val consumerFactory = DefaultKafkaConsumerFactory(
            consumerProps,
            StringDeserializer(),
            valueDeserializer
        )

        val messageListener = MessageListener<String, CryptoTransaction> { record ->
            records.add(record.value())
        }

        val containerProperties = ContainerProperties(CRYPTO_TRANSACTIONS_TOPIC).apply {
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
    fun `should send and receive CryptoTransaction message to Kafka`() {
        val transaction = CryptoTransaction(
            idempotencyKey = "6df57291-65bf-4452-98ab-74bbcc9f9d51",
            cryptoInfo = CryptoInfo(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                ticker = "BTC",
                name = "Bitcoin",
                image = "https://example.com/bitcoin.png"
            ),
            unitPrice = BigDecimal("50000.00"),
            quantity = BigDecimal("0.5"),
            currency = "USDT",
            cryptoFee = CryptoFee(
                quantity = BigDecimal("0.001"),
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                feeValueInUSDT = BigDecimal("50.00")
            ),
            transactionType = TransactionType.BUY,
            exchange = "Binance",
            orderNumber = "ORD-12345",
            date = LocalDateTime.of(2025, 11, 5, 14, 30, 0)
        )

        cryptoTransactionKafkaTemplate.send(
            CRYPTO_TRANSACTIONS_TOPIC,
            transaction
        )

        val receivedMessage = records.poll(10, TimeUnit.SECONDS)

        assertThat(receivedMessage).isNotNull
        assertThat(receivedMessage!!.idempotencyKey).isEqualTo("6df57291-65bf-4452-98ab-74bbcc9f9d51")
        assertThat(receivedMessage.cryptoInfo.coinGeckoId).isEqualTo("bitcoin")
        assertThat(receivedMessage.cryptoInfo.coinMarketCapId).isEqualTo(1L)
        assertThat(receivedMessage.cryptoInfo.ticker).isEqualTo("BTC")
        assertThat(receivedMessage.cryptoInfo.name).isEqualTo("Bitcoin")
        assertThat(receivedMessage.cryptoInfo.image).isEqualTo("https://example.com/bitcoin.png")
        assertThat(receivedMessage.unitPrice).isEqualByComparingTo(BigDecimal("50000.00"))
        assertThat(receivedMessage.quantity).isEqualByComparingTo(BigDecimal("0.5"))
        assertThat(receivedMessage.currency).isEqualTo("USDT")
        assertThat(receivedMessage.cryptoFee).isNotNull
        assertThat(receivedMessage.cryptoFee!!.quantity).isEqualByComparingTo(BigDecimal("0.001"))
        assertThat(receivedMessage.cryptoFee.coinGeckoId).isEqualTo("bitcoin")
        assertThat(receivedMessage.cryptoFee.coinMarketCapId).isEqualTo(1L)
        assertThat(receivedMessage.cryptoFee.feeValueInUSDT).isEqualByComparingTo(BigDecimal("50.00"))
        assertThat(receivedMessage.transactionType).isEqualTo(TransactionType.BUY)
        assertThat(receivedMessage.exchange).isEqualTo("Binance")
        assertThat(receivedMessage.orderNumber).isEqualTo("ORD-12345")
        assertThat(receivedMessage.date).isEqualTo(LocalDateTime.of(2025, 11, 5, 14, 30, 0))
    }
}
