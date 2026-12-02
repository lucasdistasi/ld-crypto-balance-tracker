package com.distasilucas.cryptobalancetracker.scheduler

import com.distasilucas.cryptobalancetracker.service.DateBalanceService
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class DateBalanceSchedulerTest {

    private val dateBalanceService = mockk<DateBalanceService>()
    private val dateBalanceScheduler = DateBalanceScheduler(dateBalanceService)

    @Test
    fun `should upsert daily balance when scheduler runs`() {
        justRun { dateBalanceService.upsertTodayBalance() }

        dateBalanceScheduler.updateDateBalance()

        verify(exactly = 1) { dateBalanceService.upsertTodayBalance() }
    }
}
