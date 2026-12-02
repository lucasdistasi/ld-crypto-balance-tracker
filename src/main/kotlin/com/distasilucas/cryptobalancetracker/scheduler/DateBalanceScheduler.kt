package com.distasilucas.cryptobalancetracker.scheduler

import com.distasilucas.cryptobalancetracker.service.DateBalanceService
import io.github.oshai.kotlinlogging.KotlinLogging
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.springframework.context.annotation.Profile
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
@Profile("!test")
class DateBalanceScheduler(
    private val dateBalanceService: DateBalanceService,
) {

    private val log = KotlinLogging.logger("DateBalanceScheduler")

    @SchedulerLock(name = "DateBalanceScheduler.updateDateBalance")
    @Scheduled(
        fixedDelayString = "\${app.scheduler.date-balance.every}",
        initialDelayString = "\${app.scheduler.date-balance.delayed}",
    )
    fun updateDateBalance() {
        log.info { "Running scheduler to upsert daily USD balance" }
        dateBalanceService.upsertTodayBalance()
    }
}
