package com.distasilucas.cryptobalancetracker.scheduler

import com.distasilucas.cryptobalancetracker.repository.CryptoTransactionIdempotencyRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class CryptoTransactionIdempotencyCleanupSchedulerTest {

    private val clock = Clock.fixed(Instant.parse("2026-03-19T10:20:00Z"), ZoneOffset.UTC)
    private val idempotencyRepository = mockk<CryptoTransactionIdempotencyRepository>()

    @Test
    fun `should delete records created at least three days ago`() {
        every { idempotencyRepository.deleteCreatedAtOrBefore(any()) } returns 4

        val scheduler = CryptoTransactionIdempotencyCleanupScheduler(clock, idempotencyRepository, 3)

        scheduler.deleteOldRecords()

        verify(exactly = 1) {
            idempotencyRepository.deleteCreatedAtOrBefore(Instant.parse("2026-03-16T10:20:00Z"))
        }
    }

    @Test
    fun `should use configured retention period`() {
        every { idempotencyRepository.deleteCreatedAtOrBefore(any()) } returns 2

        val scheduler = CryptoTransactionIdempotencyCleanupScheduler(clock, idempotencyRepository, 5)

        scheduler.deleteOldRecords()

        verify(exactly = 1) {
            idempotencyRepository.deleteCreatedAtOrBefore(Instant.parse("2026-03-14T10:20:00Z"))
        }
    }
}
