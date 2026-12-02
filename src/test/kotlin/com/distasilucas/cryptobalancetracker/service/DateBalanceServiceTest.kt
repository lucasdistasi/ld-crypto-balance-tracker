package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

class DateBalanceServiceTest {

    private val clock = Clock.fixed(Instant.parse("2026-12-02T12:00:00Z"), ZoneOffset.UTC)
    private val cryptoHoldingRepository = mockk<CryptoHoldingRepository>()
    private val cryptoService = mockk<CryptoService>()
    private val dateBalanceRepository = mockk<DateBalanceRepository>()
    private val dateBalanceService = DateBalanceService(
        clock,
        cryptoHoldingRepository,
        cryptoService,
        dateBalanceRepository,
    )

    @Test
    fun `should calculate and upsert total USD balance across holdings`() {
        val holdings = listOf(
            holding("bitcoin", 1L, "0.5", "BINANCE"),
            holding("bitcoin", 1L, "0.25", "LEDGER"),
            holding("ethereum", 1027L, "2", "BINANCE"),
        )
        val idSlot = slot<UUID>()
        val dateSlot = slot<LocalDate>()
        val balanceSlot = slot<BigDecimal>()

        every { cryptoHoldingRepository.findAll() } returns holdings
        every { cryptoService.retrieveAllByIds(setOf("bitcoin", "ethereum")) } returns listOf(
            cryptoResponse("bitcoin", "40000"),
            cryptoResponse("ethereum", "2000"),
        )
        justRun {
            dateBalanceRepository.upsert(capture(idSlot), capture(dateSlot), capture(balanceSlot))
        }

        dateBalanceService.upsertTodayBalance()

        assertThat(idSlot.captured).isNotNull
        assertThat(dateSlot.captured).isEqualTo(LocalDate.now(clock))
        assertThat(balanceSlot.captured).isEqualByComparingTo("34000")
        verify(exactly = 1) { cryptoHoldingRepository.findAll() }
        verify(exactly = 1) { cryptoService.retrieveAllByIds(setOf("bitcoin", "ethereum")) }
        verify(exactly = 1) { dateBalanceRepository.upsert(idSlot.captured, dateSlot.captured, balanceSlot.captured) }
    }

    @Test
    fun `should upsert zero balance when there are no holdings`() {
        val idSlot = slot<UUID>()
        val dateSlot = slot<LocalDate>()
        val balanceSlot = slot<BigDecimal>()

        every { cryptoHoldingRepository.findAll() } returns emptyList()
        justRun {
            dateBalanceRepository.upsert(capture(idSlot), capture(dateSlot), capture(balanceSlot))
        }

        dateBalanceService.upsertTodayBalance()

        assertThat(dateSlot.captured).isEqualTo(LocalDate.now(clock))
        assertThat(balanceSlot.captured).isEqualByComparingTo(BigDecimal.ZERO)
        verify(exactly = 0) { cryptoService.retrieveAllByIds(any()) }
        verify(exactly = 1) { dateBalanceRepository.upsert(idSlot.captured, dateSlot.captured, balanceSlot.captured) }
    }

    @Test
    fun `should persist the available balance when a holding has no price`() {
        val idSlot = slot<UUID>()
        val dateSlot = slot<LocalDate>()
        val balanceSlot = slot<BigDecimal>()

        every {
            cryptoHoldingRepository.findAll()
        } returns listOf(
            holding("bitcoin", 1L, "1", "BINANCE"),
            holding("ethereum", 1027L, "2", "BINANCE"),
        )
        every { cryptoService.retrieveAllByIds(setOf("bitcoin", "ethereum")) } returns listOf(
            cryptoResponse("bitcoin", "40000"),
        )
        justRun {
            dateBalanceRepository.upsert(capture(idSlot), capture(dateSlot), capture(balanceSlot))
        }

        dateBalanceService.upsertTodayBalance()

        assertThat(idSlot.captured).isNotNull
        assertThat(dateSlot.captured).isEqualTo(LocalDate.now(clock))
        assertThat(balanceSlot.captured).isEqualByComparingTo("40000")
        verify(exactly = 1) { dateBalanceRepository.upsert(idSlot.captured, dateSlot.captured, balanceSlot.captured) }
    }

    private fun holding(
        coinGeckoId: String,
        coinMarketCapId: Long,
        quantity: String,
        platformName: String,
    ) = CryptoHoldingEntity(
        coinGeckoId = coinGeckoId,
        coinMarketCapId = coinMarketCapId,
        holding = BigDecimal(quantity),
        platform = PlatformEntity(platformName, "CEX"),
    )

    private fun cryptoResponse(coinGeckoId: String, price: String) = CryptoResponse(
        name = coinGeckoId,
        coingeckoId = coinGeckoId,
        symbol = coinGeckoId.uppercase(),
        image = null,
        price = price,
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        isStablecoin = false,
    )
}
