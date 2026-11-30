package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.entity.CryptoTransactionIdempotencyEntity
import com.distasilucas.cryptobalancetracker.entity.OutboxEntity
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.ActiveProfiles
import java.time.Instant

@ActiveProfiles("postgres-test")
class CleanupRepositoriesPostgresIntegrationTest : AbstractIntegrationTest(), PostgresContainerSupport {

    @Autowired
    private lateinit var cryptoTransactionIdempotencyRepository: CryptoTransactionIdempotencyRepository

    @Autowired
    private lateinit var outboxRepository: OutboxRepository

    @BeforeEach
    fun setUp() {
        cryptoTransactionIdempotencyRepository.deleteAll()
        outboxRepository.deleteAll()
    }

    @Test
    fun `should delete idempotency records at or before cutoff and retain newer records`() {
        val cutoff = Instant.parse("2026-03-16T10:20:00Z")
        cryptoTransactionIdempotencyRepository.saveAll(
            listOf(
                CryptoTransactionIdempotencyEntity("old-key", "a".repeat(64), cutoff.minusSeconds(1)),
                CryptoTransactionIdempotencyEntity("cutoff-key", "b".repeat(64), cutoff),
                CryptoTransactionIdempotencyEntity("new-key", "c".repeat(64), cutoff.plusSeconds(1)),
            ),
        )

        val deletedCount = cryptoTransactionIdempotencyRepository.deleteCreatedAtOrBefore(cutoff)

        assertThat(deletedCount).isEqualTo(2)
        assertThat(cryptoTransactionIdempotencyRepository.findAll())
            .extracting<String> { it.idempotencyKey }
            .containsExactly("new-key")
    }

    @Test
    fun `should delete outbox records at or before cutoff and retain newer records`() {
        val cutoff = Instant.parse("2026-03-16T10:20:00Z")
        outboxRepository.saveAll(
            listOf(
                outboxEntity(cutoff.minusSeconds(1)),
                outboxEntity(cutoff),
                outboxEntity(cutoff.plusSeconds(1)),
            ),
        )

        val deletedCount = outboxRepository.deleteCreatedAtOrBefore(cutoff)

        assertThat(deletedCount).isEqualTo(2)
        assertThat(outboxRepository.findAll())
            .extracting<Instant> { it.createdAt }
            .containsExactly(cutoff.plusSeconds(1))
    }

    private fun outboxEntity(createdAt: Instant) = OutboxEntity(
        aggregateId = "aggregate",
        topic = "topic",
        type = "type",
        payload = "{}",
        createdAt = createdAt,
    )
}
