package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.constants.DATE_BALANCE_RANGE_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.DateBalanceEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.DateRange
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.response.DateBalance
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import org.springframework.test.context.ActiveProfiles
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate

@ActiveProfiles("postgres-test")
class DateBalanceServicePostgresIntegrationTest : AbstractIntegrationTest(), PostgresContainerSupport {

    @Autowired
    private lateinit var dateBalanceService: DateBalanceService

    @Autowired
    private lateinit var dateBalanceRepository: DateBalanceRepository

    @Autowired
    private lateinit var cryptoHoldingRepository: CryptoHoldingRepository

    @Autowired
    private lateinit var platformRepository: PlatformRepository

    @Autowired
    private lateinit var clock: Clock

    @Autowired
    private lateinit var cacheManager: CacheManager

    @MockkBean
    private lateinit var cryptoServiceMock: CryptoService

    private val today by lazy { LocalDate.now(clock) }

    @BeforeEach
    fun setUp() {
        cryptoHoldingRepository.deleteAll()
        platformRepository.deleteAll()
        dateBalanceRepository.deleteAll()
        cacheManager.getCache(DATE_BALANCE_RANGE_CACHE)?.clear()
    }

    @Test
    fun `should retrieve sampled historical balances from the database`() {
        val yesterday = today.minusDays(1)
        dateBalanceRepository.saveAll(
            listOf(
                DateBalanceEntity(date = yesterday, balance = BigDecimal("45000")),
                DateBalanceEntity(date = today, balance = BigDecimal("49500")),
            ),
        )

        val result = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)

        assertThat(result.balances)
            .containsExactly(
                DateBalance(yesterday, BigDecimal("45000")),
                DateBalance(today, BigDecimal("49500")),
            )
        assertThat(result.percentageChange).isEqualTo(10.0)
        assertThat(result.absoluteChange).isEqualTo("4500")

        val allHistoryResult = dateBalanceService.retrieveDatesBalance(DateRange.ALL)

        assertThat(allHistoryResult.balances)
            .containsExactly(
                DateBalance(yesterday, BigDecimal("45000")),
                DateBalance(today, BigDecimal("49500")),
            )
    }

    @Test
    fun `should update the balance for today without creating a duplicate row`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))
        cryptoHoldingRepository.save(
            CryptoHoldingEntity(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                holding = BigDecimal("1"),
                platform = platform,
            ),
        )

        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin"))
        } returns listOf(cryptoResponse(BigDecimal("45000"), BigDecimal("1")))

        dateBalanceService.upsertTodayBalance()
        val first = dateBalanceRepository.findByDate(today)!!

        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin"))
        } returns listOf(cryptoResponse(BigDecimal("50000"), BigDecimal("1")))

        dateBalanceService.upsertTodayBalance()
        val updated = dateBalanceRepository.findByDate(today)!!

        assertThat(first.id).isNotNull
        assertThat(first.balance).isEqualByComparingTo(BigDecimal("45000"))
        assertThat(first.btcBalance).isEqualByComparingTo(BigDecimal("1"))
        assertThat(updated.id).isEqualTo(first.id)
        assertThat(updated.date).isEqualTo(today)
        assertThat(updated.balance).isEqualByComparingTo(BigDecimal("50000"))
        assertThat(updated.btcBalance).isEqualByComparingTo(BigDecimal("1"))
        assertThat(dateBalanceRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should clear the stored BTC balance when the BTC price is unavailable`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))
        cryptoHoldingRepository.save(
            CryptoHoldingEntity(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                holding = BigDecimal("1"),
                platform = platform,
            ),
        )
        val existing = dateBalanceRepository.save(
            DateBalanceEntity(
                date = today,
                balance = BigDecimal("45000"),
                btcBalance = BigDecimal("1"),
            ),
        )

        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin"))
        } returns listOf(cryptoResponse(BigDecimal("45000"), null))

        dateBalanceService.upsertTodayBalance()
        val updated = dateBalanceRepository.findByDate(today)!!

        assertThat(updated.id).isEqualTo(existing.id)
        assertThat(updated.balance).isEqualByComparingTo(BigDecimal("45000"))
        assertThat(updated.btcBalance).isNull()
        assertThat(dateBalanceRepository.count()).isEqualTo(1)
    }

    private fun cryptoResponse(price: BigDecimal, btcPrice: BigDecimal?) = CryptoResponse(
        name = "Bitcoin",
        coingeckoId = "bitcoin",
        symbol = "BTC",
        image = null,
        price = Price(usd = price, btc = btcPrice),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = false,
    )
}
