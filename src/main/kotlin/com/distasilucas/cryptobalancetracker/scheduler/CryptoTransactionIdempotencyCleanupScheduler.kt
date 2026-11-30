package com.distasilucas.cryptobalancetracker.scheduler

import com.distasilucas.cryptobalancetracker.repository.CryptoTransactionIdempotencyRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Profile
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant
import java.time.temporal.ChronoUnit

@Component
@Profile("!test")
class CryptoTransactionIdempotencyCleanupScheduler(
    private val clock: Clock,
    private val cryptoTransactionIdempotencyRepository: CryptoTransactionIdempotencyRepository,
    @param:Value("\${app.scheduler.idempotency-cleanup.retention-days}")
    private val retentionDays: Long,
) {

    private val log = KotlinLogging.logger("CryptoTransactionIdempotencyCleanupScheduler")

    @Transactional
    @SchedulerLock(name = "CryptoTransactionIdempotencyCleanupScheduler.deleteOldRecords")
    @Scheduled(
        fixedDelayString = "\${app.scheduler.idempotency-cleanup.every}",
        initialDelayString = "\${app.scheduler.idempotency-cleanup.delayed}",
    )
    fun deleteOldRecords() {
        val cutoff = Instant.now(clock).minus(retentionDays, ChronoUnit.DAYS)
        val deletedCount = cryptoTransactionIdempotencyRepository.deleteCreatedAtOrBefore(cutoff)

        log.info { "Deleted $deletedCount idempotency records created at or before $cutoff" }
    }
}
