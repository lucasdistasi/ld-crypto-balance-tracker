package com.distasilucas.cryptobalancetracker.scheduler

import com.distasilucas.cryptobalancetracker.repository.OutboxRepository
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
class OutboxCleanupScheduler(
    private val clock: Clock,
    private val outboxRepository: OutboxRepository,
    @param:Value("\${app.scheduler.outbox-cleanup.retention-days}")
    private val retentionDays: Long,
) {

    private val log = KotlinLogging.logger("OutboxCleanupScheduler")

    @Transactional
    @SchedulerLock(name = "OutboxCleanupScheduler.deleteOldRecords")
    @Scheduled(
        fixedDelayString = "\${app.scheduler.outbox-cleanup.every}",
        initialDelayString = "\${app.scheduler.outbox-cleanup.delayed}",
    )
    fun deleteOldRecords() {
        val cutoff = Instant.now(clock).minus(retentionDays, ChronoUnit.DAYS)
        val deletedCount = outboxRepository.deleteCreatedAtOrBefore(cutoff)

        log.info { "Deleted $deletedCount outbox records created at or before $cutoff" }
    }
}
