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
                DateBalanceEntity(date = yesterday, balance = BigDecimal("100")),
                DateBalanceEntity(date = today, balance = BigDecimal("150")),
            ),
        )

        val result = dateBalanceService.retrieveDatesBalance(DateRange.LAST_DAY)

        assertThat(result.balances).containsExactly(
            DateBalance(yesterday, BigDecimal("100")),
            DateBalance(today, BigDecimal("150")),
        )
        assertThat(result.percentageChange).isEqualTo(50.0)
        assertThat(result.absoluteChange).isEqualTo("50")

        val allHistoryResult = dateBalanceService.retrieveDatesBalance(DateRange.ALL)

        assertThat(allHistoryResult.balances).containsExactly(
            DateBalance(yesterday, BigDecimal("100")),
            DateBalance(today, BigDecimal("150")),
        )
    }

    @Test
    fun `should update the balance for today without creating a duplicate row`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))
        cryptoHoldingRepository.save(
            CryptoHoldingEntity(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                holding = BigDecimal("2"),
                platform = platform,
            ),
        )

        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse(BigDecimal("100")))

        dateBalanceService.upsertTodayBalance()
        val first = dateBalanceRepository.findByDate(today)!!

        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse(BigDecimal("125")))

        dateBalanceService.upsertTodayBalance()
        val updated = dateBalanceRepository.findByDate(today)!!

        assertThat(first.id).isNotNull
        assertThat(updated.id).isEqualTo(first.id)
        assertThat(updated.date).isEqualTo(today)
        assertThat(updated.balance).isEqualByComparingTo(BigDecimal("250"))
        assertThat(dateBalanceRepository.count()).isEqualTo(1)
    }

    private fun cryptoResponse(price: BigDecimal) = CryptoResponse(
        name = "Bitcoin",
        coingeckoId = "bitcoin",
        symbol = "BTC",
        image = null,
        price = Price(usd = price, btc = null),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = false,
    )
}
