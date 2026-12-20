package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.DateBalanceEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.DateRange
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.response.BalanceSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.BtcDateBalance
import com.distasilucas.cryptobalancetracker.model.response.DateBalance
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBtcBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBalanceResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifySequence
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

private val BITCOIN_USD_PRICE = BigDecimal("40000")
private val BITCOIN_BTC_PRICE = BigDecimal.ONE
private val ETHEREUM_USD_PRICE = BigDecimal("2000")
private val ETHEREUM_BTC_PRICE = BigDecimal("0.05")

class DateBalanceServiceTest {

    private val clock = Clock.fixed(Instant.parse("2026-12-02T12:00:00Z"), ZoneOffset.UTC)
    private val cryptoHoldingRepositoryMock = mockk<CryptoHoldingRepository>()
    private val cryptoServiceMock = mockk<CryptoService>()
    private val dateBalanceRepositoryMock = mockk<DateBalanceRepository>()
    private val dateBalanceService = DateBalanceService(
        clock,
        cryptoHoldingRepositoryMock,
        cryptoServiceMock,
        dateBalanceRepositoryMock,
    )

    @Test
    fun `should calculate 24h changes from the stored today and yesterday balances`() {
        val today = LocalDate.now(clock)
        val yesterday = today.minusDays(1)

        every {
            dateBalanceRepositoryMock.findByDate(today)
        } returns DateBalanceEntity(date = today, balance = BigDecimal("200"))
        every {
            dateBalanceRepositoryMock.findByDate(yesterday)
        } returns DateBalanceEntity(date = yesterday, balance = BigDecimal("150"))

        val result = dateBalanceService.retrieveBalanceSummary()

        assertThat(result).isEqualTo(
            BalanceSummaryResponse(
                balance = BigDecimal("200"),
                netChange24h = BigDecimal("50"),
                percentChange24h = 33.33,
            ),
        )
        verifySequence {
            dateBalanceRepositoryMock.findByDate(today)
            dateBalanceRepositoryMock.findByDate(yesterday)
        }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findAll() }
    }

    @Test
    fun `should calculate today's balance from holdings when no daily balance exists`() {
        val today = LocalDate.now(clock)
        val yesterday = today.minusDays(1)

        every { dateBalanceRepositoryMock.findByDate(today) } returns null
        every { cryptoHoldingRepositoryMock.findAll() } returns listOf(holding("bitcoin", 1L, "0.5", "BINANCE"))
        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse("bitcoin", BITCOIN_USD_PRICE))
        every {
            dateBalanceRepositoryMock.findByDate(yesterday)
        } returns DateBalanceEntity(date = yesterday, balance = BigDecimal("15000"))

        val result = requireNotNull(dateBalanceService.retrieveBalanceSummary())

        assertThat(result.balance).isEqualByComparingTo(BigDecimal("20000"))
        assertThat(result.netChange24h).isEqualByComparingTo(BigDecimal("5000"))
        assertThat(result.percentChange24h).isEqualTo(33.33)
        verifySequence {
            dateBalanceRepositoryMock.findByDate(today)
            cryptoHoldingRepositoryMock.findAll()
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin"))
            dateBalanceRepositoryMock.findByDate(yesterday)
        }
    }

    @Test
    fun `should report the full balance as net change when yesterday's balance is missing`() {
        val today = LocalDate.now(clock)
        val yesterday = today.minusDays(1)

        every {
            dateBalanceRepositoryMock.findByDate(today)
        } returns DateBalanceEntity(date = today, balance = BigDecimal("123.45"))
        every { dateBalanceRepositoryMock.findByDate(yesterday) } returns null

        val result = dateBalanceService.retrieveBalanceSummary()

        assertThat(result).isEqualTo(
            BalanceSummaryResponse(
                balance = BigDecimal("123.45"),
                netChange24h = BigDecimal("123.45"),
                percentChange24h = 100.0,
            ),
        )
    }

    @Test
    fun `should return no balance summary when there is no current history or holdings`() {
        val today = LocalDate.now(clock)

        every { dateBalanceRepositoryMock.findByDate(today) } returns null
        every { cryptoHoldingRepositoryMock.findAll() } returns emptyList()

        val result = dateBalanceService.retrieveBalanceSummary()

        assertThat(result).isNull()
        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
        verify(exactly = 0) { dateBalanceRepositoryMock.findByDate(today.minusDays(1)) }
    }

    @Test
    fun `should calculate and upsert total USD and BTC balances across holdings`() {
        val holdings = listOf(
            holding("bitcoin", 1L, "0.5", "BINANCE"),
            holding("bitcoin", 1L, "0.25", "LEDGER"),
            holding("ethereum", 1027L, "2", "BINANCE"),
        )
        val idSlot = slot<UUID>()
        val today = LocalDate.now(clock)

        every { cryptoHoldingRepositoryMock.findAll() } returns holdings
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum"))
        } returns listOf(
            cryptoResponse("bitcoin", BITCOIN_USD_PRICE, BITCOIN_BTC_PRICE),
            cryptoResponse("ethereum", ETHEREUM_USD_PRICE, ETHEREUM_BTC_PRICE),
        )
        justRun {
            dateBalanceRepositoryMock.upsert(
                capture(idSlot),
                today,
                match { it.compareTo(BigDecimal("34000")) == 0 },
                BigDecimal("0.85000000"),
            )
        }

        dateBalanceService.upsertTodayBalance()

        assertThat(idSlot.captured).isNotNull
        verify(exactly = 1) { cryptoHoldingRepositoryMock.findAll() }
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum")) }
        verify(exactly = 1) {
            dateBalanceRepositoryMock.upsert(
                idSlot.captured,
                today,
                match { it.compareTo(BigDecimal("34000")) == 0 },
                BigDecimal("0.85000000"),
            )
        }
    }

    @Test
    fun `should upsert zero balance when there are no holdings`() {
        val idSlot = slot<UUID>()
        val today = LocalDate.now(clock)

        every { cryptoHoldingRepositoryMock.findAll() } returns emptyList()
        justRun {
            dateBalanceRepositoryMock.upsert(capture(idSlot), today, BigDecimal.ZERO, BigDecimal.ZERO)
        }

        dateBalanceService.upsertTodayBalance()

        verify(exactly = 0) { cryptoServiceMock.retrieveAllByIds(any()) }
        verify(exactly = 1) {
            dateBalanceRepositoryMock.upsert(idSlot.captured, today, BigDecimal.ZERO, BigDecimal.ZERO)
        }
    }

    @Test
    fun `should persist the available balance when a holding has no price`() {
        val idSlot = slot<UUID>()
        val today = LocalDate.now(clock)

        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1L, "1", "BINANCE"),
            holding("ethereum", 1027L, "2", "BINANCE"),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum"))
        } returns listOf(cryptoResponse("bitcoin", BITCOIN_USD_PRICE))
        justRun {
            dateBalanceRepositoryMock.upsert(
                capture(idSlot),
                today,
                match { it.compareTo(BigDecimal("40000")) == 0 },
                null,
            )
        }

        dateBalanceService.upsertTodayBalance()

        assertThat(idSlot.captured).isNotNull
        verify(exactly = 1) {
            dateBalanceRepositoryMock.upsert(
                idSlot.captured,
                today,
                match { it.compareTo(BigDecimal("40000")) == 0 },
                null,
            )
        }
    }

    @Test
    fun `should save the known BTC balance when any crypto has a non-positive BTC price`() {
        val idSlot = slot<UUID>()
        val today = LocalDate.now(clock)

        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(
            holding("bitcoin", 1L, "1", "BINANCE"),
            holding("ethereum", 1027L, "2", "BINANCE"),
        )
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "ethereum"))
        } returns listOf(
            cryptoResponse("bitcoin", BITCOIN_USD_PRICE, BITCOIN_BTC_PRICE),
            cryptoResponse("ethereum", ETHEREUM_USD_PRICE, BigDecimal.ZERO),
        )
        justRun {
            dateBalanceRepositoryMock.upsert(
                capture(idSlot),
                today,
                match { it.compareTo(BigDecimal("44000")) == 0 },
                match { it.compareTo(BigDecimal.ONE) == 0 },
            )
        }

        dateBalanceService.upsertTodayBalance()

        verify(exactly = 1) {
            dateBalanceRepositoryMock.upsert(
                idSlot.captured,
                today,
                match { it.compareTo(BigDecimal("44000")) == 0 },
                match { it.compareTo(BigDecimal.ONE) == 0 },
            )
        }
    }

    @Test
    fun `should round the saved BTC balance to satoshi precision`() {
        val idSlot = slot<UUID>()
        val today = LocalDate.now(clock)

        every {
            cryptoHoldingRepositoryMock.findAll()
        } returns listOf(holding("ethereum", 1027L, "0.0000003", "BINANCE"))
        every {
            cryptoServiceMock.retrieveAllByIds(setOf("ethereum"))
        } returns listOf(cryptoResponse("ethereum", ETHEREUM_USD_PRICE, ETHEREUM_BTC_PRICE))
        justRun {
            dateBalanceRepositoryMock.upsert(
                capture(idSlot),
                today,
                match { it.compareTo(BigDecimal("0.0006")) == 0 },
                BigDecimal("0.00000002"),
            )
        }

        dateBalanceService.upsertTodayBalance()

        verify(exactly = 1) {
            dateBalanceRepositoryMock.upsert(
                idSlot.captured,
                today,
                match { it.compareTo(BigDecimal("0.0006")) == 0 },
                BigDecimal("0.00000002"),
            )
        }
    }

    @Test
    fun `should return sampled historical balances and changes for a date range`() {
        val yesterday = LocalDate.now(clock).minusDays(1)
        val today = LocalDate.now(clock)
        val balances = listOf(
            DateBalanceEntity(date = yesterday, balance = BigDecimal("100")),
            DateBalanceEntity(date = today, balance = BigDecimal("150")),
        )
        val sampleDatesSlot = slot<List<LocalDate>>()

        every {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(capture(sampleDatesSlot))
        } returns balances

        val result = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)

        assertThat(result).isEqualTo(
            HistoricalBalanceResponse(
                balances = listOf(
                    DateBalance(yesterday, BigDecimal("100")),
                    DateBalance(today, BigDecimal("150")),
                ),
                percentageChange = BigDecimal("50.00"),
                absoluteChange = BigDecimal("50"),
            ),
        )
        assertThat(sampleDatesSlot.captured).containsExactly(yesterday, today)
        verify(exactly = 1) {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(listOf(yesterday, today))
        }
    }

    @Test
    fun `should return sampled BTC balances including unavailable dates and compare valued endpoints`() {
        val start = LocalDate.now(clock).minusDays(7)
        val unavailableDate = LocalDate.now(clock).minusDays(3)
        val end = LocalDate.now(clock)
        val sampleDatesSlot = slot<List<LocalDate>>()

        every {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(capture(sampleDatesSlot))
        } returns listOf(
            DateBalanceEntity(date = start, balance = BigDecimal("100"), btcBalance = BigDecimal("0.0035")),
            DateBalanceEntity(date = unavailableDate, balance = BigDecimal("110"), btcBalance = null),
            DateBalanceEntity(date = end, balance = BigDecimal("120"), btcBalance = BigDecimal("0.004")),
        )

        val result = dateBalanceService.retrieveBtcDatesBalance(DateRange.ONE_WEEK)

        assertThat(result).isEqualTo(
            HistoricalBtcBalanceResponse(
                balances = listOf(
                    BtcDateBalance(start, BigDecimal("0.0035")),
                    BtcDateBalance(unavailableDate, null),
                    BtcDateBalance(end, BigDecimal("0.004")),
                ),
                percentageChange = 14.29,
                absoluteChange = BigDecimal("0.0005"),
            ),
        )
        assertThat(sampleDatesSlot.captured).hasSize(DateRange.ONE_WEEK.targetPoints)
        verify(exactly = 1) {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(sampleDatesSlot.captured)
        }
    }

    @Test
    fun `should return null BTC changes when fewer than two sampled balances are valued`() {
        val yesterday = LocalDate.now(clock).minusDays(1)
        val today = LocalDate.now(clock)

        every {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(listOf(yesterday, today))
        } returns listOf(
            DateBalanceEntity(date = yesterday, balance = BigDecimal("100"), btcBalance = null),
            DateBalanceEntity(date = today, balance = BigDecimal("150"), btcBalance = BigDecimal("0.01")),
        )

        val result = dateBalanceService.retrieveBtcDatesBalance(DateRange.LAST_DAY)

        assertThat(result.balances).containsExactly(
            BtcDateBalance(yesterday, null),
            BtcDateBalance(today, BigDecimal("0.01")),
        )
        assertThat(result.percentageChange).isNull()
        assertThat(result.absoluteChange).isNull()
    }

    @Test
    fun `should return empty BTC history and null changes when no history exists`() {
        val today = LocalDate.now(clock)

        every {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(listOf(today.minusDays(1), today))
        } returns emptyList()

        val result = dateBalanceService.retrieveBtcDatesBalance(DateRange.LAST_DAY)

        assertThat(result).isEqualTo(HistoricalBtcBalanceResponse(emptyList(), null, null))
    }

    @Test
    fun `should return empty historical response when the requested range has no records`() {
        val today = LocalDate.now(clock)

        every {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(listOf(today.minusDays(1), today))
        } returns emptyList()

        val result = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)

        assertThat(result).isEqualTo(
            HistoricalBalanceResponse(
                balances = emptyList(),
                percentageChange = BigDecimal.ZERO,
                absoluteChange = BigDecimal.ZERO,
            ),
        )
        verify(exactly = 1) {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(listOf(today.minusDays(1), today))
        }
    }

    @Test
    fun `should return empty historical response when the requested range has only one record`() {
        val today = LocalDate.now(clock)

        every {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(listOf(today.minusDays(1), today))
        } returns listOf(DateBalanceEntity(date = today, balance = BigDecimal("100")))

        val result = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)

        assertThat(result).isEqualTo(
            HistoricalBalanceResponse(
                balances = emptyList(),
                percentageChange = BigDecimal.ZERO,
                absoluteChange = BigDecimal.ZERO,
            ),
        )
    }

    @ParameterizedTest
    @EnumSource(
        value = DateRange::class,
        names = ["THREE_DAYS", "ONE_WEEK", "ONE_MONTH", "THREE_MONTHS", "SIX_MONTHS", "ONE_YEAR"],
    )
    fun `should sample the configured dates for each predefined range`(dateRange: DateRange) {
        val today = LocalDate.now(clock)
        val from = today.minusDays(dateRange.days!!.toLong())
        val sampleDatesSlot = slot<List<LocalDate>>()

        every {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(capture(sampleDatesSlot))
        } answers {
            listOf(
                DateBalanceEntity(date = sampleDatesSlot.captured.first(), balance = BigDecimal("100")),
                DateBalanceEntity(date = sampleDatesSlot.captured.last(), balance = BigDecimal("200")),
            )
        }

        val result = dateBalanceService.retrieveDatesBalance(dateRange)

        assertThat(sampleDatesSlot.captured).hasSize(dateRange.targetPoints)
        assertThat(sampleDatesSlot.captured.first()).isEqualTo(from)
        assertThat(sampleDatesSlot.captured.last()).isEqualTo(today)
        assertThat(sampleDatesSlot.captured).isSorted
        assertThat(result.balances.map { it.date }).containsExactly(from, today)
        assertThat(result.percentageChange).isEqualTo(100.0)
        assertThat(result.absoluteChange).isEqualTo("100")
    }

    @Test
    fun `should return empty historical response when ALL has fewer than two dates`() {
        val balance = DateBalanceEntity(date = LocalDate.now(clock), balance = BigDecimal("100"))

        every { dateBalanceRepositoryMock.findFirstByOrderByDateAsc() } returns balance
        every { dateBalanceRepositoryMock.findFirstByOrderByDateDesc() } returns balance

        val result = dateBalanceService.retrieveDatesBalance(DateRange.ALL)

        assertThat(result).isEqualTo(
            HistoricalBalanceResponse(
                balances = emptyList(),
                percentageChange = BigDecimal.ZERO,
                absoluteChange = BigDecimal.ZERO,
            ),
        )
        verify(exactly = 0) { dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(any()) }
    }

    @Test
    fun `should calculate a one hundred percent change when the oldest balance is zero`() {
        val yesterday = LocalDate.now(clock).minusDays(1)
        val today = LocalDate.now(clock)

        every {
            dateBalanceRepositoryMock.findAllByDateInOrderByDateAsc(listOf(yesterday, today))
        } returns listOf(
            DateBalanceEntity(date = yesterday, balance = BigDecimal.ZERO),
            DateBalanceEntity(date = today, balance = BigDecimal("12.34")),
        )

        val result = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)

        assertThat(result.percentageChange).isEqualTo(100.0)
        assertThat(result.absoluteChange).isEqualTo("12.34")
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

    private fun cryptoResponse(
        coinGeckoId: String,
        price: BigDecimal,
        btcPrice: BigDecimal? = null,
    ) = CryptoResponse(
        name = coinGeckoId,
        coingeckoId = coinGeckoId,
        symbol = coinGeckoId.uppercase(),
        image = null,
        price = Price(usd = price, btc = btcPrice),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = false,
    )
}
