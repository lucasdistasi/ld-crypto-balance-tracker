package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.CryptoHolding
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import com.distasilucas.cryptobalancetracker.service.external.CryptoServiceClient
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import jakarta.validation.ConstraintViolationException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.queryForObject
import org.springframework.test.context.ActiveProfiles
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.sql.SQLException
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@ActiveProfiles("postgres-test")
class CryptoHoldingServicePostgresIntegrationTest : AbstractIntegrationTest(), PostgresContainerSupport {

    @Autowired
    private lateinit var cryptoHoldingService: CryptoHoldingService

    @Autowired
    private lateinit var cryptoHoldingRepository: CryptoHoldingRepository

    @Autowired
    private lateinit var platformRepository: PlatformRepository

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @MockkBean
    private lateinit var cryptoServiceClientMock: CryptoServiceClient

    private lateinit var platformId: UUID

    @BeforeEach
    fun setUp() {
        cryptoHoldingRepository.deleteAll()
        platformRepository.deleteAll()
        platformId = platformRepository.save(PlatformEntity("BINANCE", "CEX")).id!!

        every { cryptoServiceClientMock.retrieveCryptoByIds("tether", 825L) } returns stablecoinResponse()
        every { cryptoServiceClientMock.saveCrypto(any()) } returns Unit
    }

    @Test
    fun `should insert holding on first upsert and accumulate on second`() {
        val first = cryptoHoldingService.upsertStablecoinHolding(
            StablecoinHoldingRequest("tether", 825L, BigDecimal("100.0"), platformId),
        )
        val second = cryptoHoldingService.upsertStablecoinHolding(
            StablecoinHoldingRequest("tether", 825L, BigDecimal("50.0"), platformId),
        )

        assertThat(first.id).isNotNull
        assertThat(first.holding).isEqualByComparingTo(BigDecimal("100.0"))
        assertThat(second.id).isEqualTo(first.id)
        assertThat(second.holding).isEqualByComparingTo(BigDecimal("150.0"))
        assertThat(cryptoHoldingRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should reject a non-positive holding through JPA bean validation`() {
        val exception = assertThrows<ConstraintViolationException> {
            cryptoHoldingRepository.saveAndFlush(
                CryptoHoldingEntity(
                    coinGeckoId = "invalid-holding",
                    coinMarketCapId = 1L,
                    holding = BigDecimal.ZERO,
                    platform = platformRepository.getReferenceById(platformId),
                )
            )
        }

        assertThat(exception.constraintViolations)
            .extracting<String> { it.propertyPath.toString() }
            .containsExactly("holding")
        assertThat(cryptoHoldingRepository.count()).isZero()
    }

    @Test
    fun `should allow a positive holding inserted directly into postgres`() {
        val holding = BigDecimal("0.000000000000000001")
        val id = UUID.randomUUID()

        jdbcTemplate.update(
            """
                INSERT INTO holdings (id, coingecko_id, coinmarketcap_id, holding, platform_id)
                VALUES (?, ?, ?, ?, ?)
            """,
            id,
            "direct-sql-positive",
            1L,
            holding,
            platformId,
        )

        val insertedHolding = jdbcTemplate.queryForObject<BigDecimal>("SELECT holding FROM holdings WHERE id = ?", id)

        assertThat(insertedHolding).isEqualByComparingTo(holding)
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-0.000000000000000001"])
    fun `should reject a non-positive holding inserted directly into postgres`(holding: String) {
        val exception = assertThrows<DataIntegrityViolationException> {
            jdbcTemplate.update(
                """
                    INSERT INTO holdings (id, coingecko_id, coinmarketcap_id, holding, platform_id)
                    VALUES (?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                "direct-sql-invalid-${holding.replace('-', 'n')}",
                1L,
                BigDecimal(holding),
                platformId,
            )
        }

        val sqlException = generateSequence(exception.cause) { it.cause }
            .filterIsInstance<SQLException>()
            .first()

        assertThat(sqlException.sqlState).isEqualTo("23514")
        assertThat(sqlException.message).contains("chk_holdings_holding_positive")
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    fun `should merge concurrent first-time upserts into one row`() {
        val threadCount = 16
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(threadCount)
        val executor = Executors.newFixedThreadPool(threadCount)

        repeat(threadCount) { i ->
            executor.submit {
                try {
                    startLatch.await()
                    cryptoHoldingService.upsertStablecoinHolding(
                        StablecoinHoldingRequest("tether", 825L, BigDecimal(i + 1), platformId),
                    )
                } finally {
                    doneLatch.countDown()
                }
            }
        }

        startLatch.countDown()
        assertThat(doneLatch.await(30, TimeUnit.SECONDS)).isTrue()
        executor.shutdown()
        assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue()

        val rows = cryptoHoldingRepository.findAll()
        assertThat(rows).hasSize(1)
        assertThat(rows.first().holding).isEqualByComparingTo(BigDecimal("136"))
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    fun `should serialize concurrent incremental upserts on existing row`() {
        cryptoHoldingService.upsertStablecoinHolding(
            StablecoinHoldingRequest("tether", 825L, BigDecimal("100.0"), platformId),
        )

        val threadCount = 16
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(threadCount)
        val executor = Executors.newFixedThreadPool(threadCount)

        repeat(threadCount) {
            executor.submit {
                try {
                    startLatch.await()
                    cryptoHoldingService.upsertStablecoinHolding(
                        StablecoinHoldingRequest("tether", 825L, BigDecimal("10.0"), platformId),
                    )
                } finally {
                    doneLatch.countDown()
                }
            }
        }

        startLatch.countDown()
        assertThat(doneLatch.await(30, TimeUnit.SECONDS)).isTrue()
        executor.shutdown()
        assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue()

        val rows = cryptoHoldingRepository.findAll()
        assertThat(rows).hasSize(1)
        assertThat(rows.first().holding).isEqualByComparingTo(BigDecimal("260"))
    }

    @Test
    fun `should roll back upsertHolding when saveCrypto fails`() {
        every { cryptoServiceClientMock.saveCrypto(any()) } throws ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Symbol mismatch",
        )

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.upsertStablecoinHolding(
                StablecoinHoldingRequest("tether", 825L, BigDecimal("100.0"), platformId),
            )
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(cryptoHoldingRepository.count()).isEqualTo(0)
    }

    @Test
    fun `should retrieve sellable and stablecoin holdings for the platform`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "bitcoin", 1L, BigDecimal("0.5"), platformId)
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("100"), platformId)

        every {
            cryptoServiceClientMock.retrieveAllByIds(setOf("bitcoin", "tether"))
        } returns listOf(
            cryptoResponse("bitcoin", "Bitcoin", "BTC", isStablecoin = false),
            stablecoinResponse(),
        )

        val sellableHoldings = cryptoHoldingService.getSellableHoldings(platformId)
        val stablecoinHoldings = cryptoHoldingService.getStablecoinHoldings(platformId)

        assertThat(sellableHoldings).containsExactly(CryptoHolding("Bitcoin", "BTC"))
        assertThat(stablecoinHoldings).containsExactly(CryptoHolding("Tether", "USDT"))
    }

    private fun cryptoResponse(
        coingeckoId: String,
        name: String,
        symbol: String,
        isStablecoin: Boolean
    ) = CryptoResponse(
        name = name,
        coingeckoId = coingeckoId,
        symbol = symbol,
        image = null,
        price = "1.00",
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        isStablecoin = isStablecoin,
    )

    private fun stablecoinResponse() = CryptoResponse(
        name = "Tether",
        coingeckoId = "tether",
        symbol = "USDT",
        image = null,
        price = "1.00",
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        isStablecoin = true,
    )
}
