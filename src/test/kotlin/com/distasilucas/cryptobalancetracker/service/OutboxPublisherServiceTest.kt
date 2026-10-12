package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.OutboxEntity
import com.distasilucas.cryptobalancetracker.model.TransactionType
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoFee
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoInfo
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoTransaction
import com.distasilucas.cryptobalancetracker.repository.OutboxRepository
import io.mockk.checkUnnecessaryStub
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifySequence
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import tools.jackson.databind.ObjectMapper
import java.math.BigDecimal
import java.time.LocalDateTime

private const val SAVE_CRYPTO_TRANSACTION_TOPIC = "crypto-transactions"
private const val CRYPTO_TRANSACTION_CREATED_TYPE = "CryptoTransactionCreated"

class OutboxPublisherServiceTest {

    private val outboxRepositoryMock = mockk<OutboxRepository>()
    private val objectMapperMock = mockk<ObjectMapper>()
    private val outboxPublisherService = OutboxPublisherService(outboxRepositoryMock, objectMapperMock)

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(outboxRepositoryMock, objectMapperMock)
        checkUnnecessaryStub(outboxRepositoryMock, objectMapperMock)
    }

    @Test
    fun `should serialize CryptoTransaction and save OutboxEntity`() {
        val aggregateId = "bitcoin_BINANCE"
        val topic = SAVE_CRYPTO_TRANSACTION_TOPIC
        val type = CRYPTO_TRANSACTION_CREATED_TYPE
        val cryptoTransaction = cryptoTransaction()
        val expectedJson = """
            {
              "idempotencyKey": "transaction-123",
              "cryptoInfo": {
                "coinGeckoId": "bitcoin",
                "coinMarketCapId": 1,
                "ticker": "BTC",
                "name": "Bitcoin",
                "image": "https://example.com/bitcoin.png"
              },
              "unitPrice": 50000,
              "quantity": 0.5,
              "currency": "USDT",
              "cryptoFee": {
                "quantity": 0.01,
                "coinGeckoId": "ethereum",
                "coinMarketCapId": 1027,
                "feeValueInUSDT": 30.00
              },
              "transactionType": "BUY",
              "exchange": "BINANCE",
              "orderNumber": "order-123",
              "date": "2026-10-12T10:30:00"
            }
        """
        val outboxEntitySlot = slot<OutboxEntity>()

        every { objectMapperMock.writeValueAsString(cryptoTransaction) } returns expectedJson
        every { outboxRepositoryMock.save(capture(outboxEntitySlot)) } answers { firstArg() }

        outboxPublisherService.publishOutboxEvent(aggregateId, topic, type, cryptoTransaction)

        verifySequence {
            objectMapperMock.writeValueAsString(cryptoTransaction)
            outboxRepositoryMock.save(outboxEntitySlot.captured)
        }

        with(outboxEntitySlot.captured) {
            assertThat(this.aggregateId).isEqualTo(aggregateId)
            assertThat(this.topic).isEqualTo(topic)
            assertThat(this.type).isEqualTo(type)
            assertThat(this.payload).isEqualTo(expectedJson)
        }
    }

    @Test
    fun `should not save an outbox row when serialization fails`() {
        val aggregateId = "bitcoin_BINANCE"
        val topic = SAVE_CRYPTO_TRANSACTION_TOPIC
        val type = CRYPTO_TRANSACTION_CREATED_TYPE
        val cryptoTransaction = cryptoTransaction()
        val serializationFailure = IllegalStateException("Serialization failed")

        every { objectMapperMock.writeValueAsString(cryptoTransaction) } throws serializationFailure

        val exception = assertThrows<IllegalStateException> {
            outboxPublisherService.publishOutboxEvent(aggregateId, topic, type, cryptoTransaction)
        }

        assertThat(exception).isSameAs(serializationFailure)
        verify(exactly = 0) { outboxRepositoryMock.save(any()) }
        verify(exactly = 1) { objectMapperMock.writeValueAsString(cryptoTransaction) }
    }

    private fun cryptoTransaction() = CryptoTransaction(
        idempotencyKey = "transaction-123",
        cryptoInfo = CryptoInfo(
            coinGeckoId = "bitcoin",
            coinMarketCapId = 1L,
            ticker = "BTC",
            name = "Bitcoin",
            image = "https://example.com/bitcoin.png"
        ),
        unitPrice = BigDecimal("50000"),
        quantity = BigDecimal("0.5"),
        currency = "USDT",
        cryptoFee = CryptoFee(
            quantity = BigDecimal("0.01"),
            coinGeckoId = "ethereum",
            coinMarketCapId = 1027L,
            feeValueInUSDT = BigDecimal("30.00")
        ),
        transactionType = TransactionType.BUY,
        exchange = "BINANCE",
        orderNumber = "order-123",
        date = LocalDateTime.of(2026, 10, 12, 10, 30)
    )
}
