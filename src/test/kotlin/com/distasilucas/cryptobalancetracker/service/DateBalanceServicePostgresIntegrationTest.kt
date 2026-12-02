package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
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

    @MockkBean
    private lateinit var cryptoServiceMock: CryptoService

    private val today by lazy { LocalDate.now(clock) }

    @BeforeEach
    fun setUp() {
        cryptoHoldingRepository.deleteAll()
        platformRepository.deleteAll()
        dateBalanceRepository.deleteAll()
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

        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse("100"))

        dateBalanceService.upsertTodayBalance()
        val first = dateBalanceRepository.findByDate(today)!!

        every { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) } returns listOf(cryptoResponse("125"))

        dateBalanceService.upsertTodayBalance()
        val updated = dateBalanceRepository.findByDate(today)!!

        assertThat(first.id).isNotNull
        assertThat(updated.id).isEqualTo(first.id)
        assertThat(updated.date).isEqualTo(today)
        assertThat(updated.usdBalance).isEqualByComparingTo(BigDecimal("250"))
        assertThat(dateBalanceRepository.count()).isEqualTo(1)
    }

    private fun cryptoResponse(price: String) = CryptoResponse(
        name = "Bitcoin",
        coingeckoId = "bitcoin",
        symbol = "BTC",
        image = null,
        price = price,
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        isStablecoin = false,
    )
}
