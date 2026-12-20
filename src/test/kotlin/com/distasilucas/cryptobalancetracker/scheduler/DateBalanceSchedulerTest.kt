package com.distasilucas.cryptobalancetracker.scheduler

import com.distasilucas.cryptobalancetracker.service.DateBalanceService
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class DateBalanceSchedulerTest {

    private val dateBalanceServiceMock = mockk<DateBalanceService>()
    private val dateBalanceScheduler = DateBalanceScheduler(dateBalanceServiceMock)

    @Test
    fun `should upsert daily balance when scheduler runs`() {
        justRun { dateBalanceServiceMock.upsertTodayBalance() }

        dateBalanceScheduler.updateDateBalance()

        verify(exactly = 1) { dateBalanceServiceMock.upsertTodayBalance() }
    }
}
