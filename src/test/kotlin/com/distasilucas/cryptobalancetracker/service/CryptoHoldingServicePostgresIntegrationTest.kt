package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHolding
import com.distasilucas.cryptobalancetracker.model.CryptoTransactionHoldings
import com.distasilucas.cryptobalancetracker.model.command.UpsertStablecoinHoldingCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.verify
import jakarta.validation.ConstraintViolationException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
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
import java.util.stream.Stream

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
    private lateinit var cryptoServiceMock: CryptoService

    private lateinit var platformId: UUID

    @BeforeEach
    fun setUp() {
        cryptoHoldingRepository.deleteAll()
        platformRepository.deleteAll()
        platformId = platformRepository.save(PlatformEntity("BINANCE", "CEX")).id!!

        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoinResponse()
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
    }

    @Test
    fun `should create holding on first upsert and replace its balance on second`() {
        val first = cryptoHoldingService.upsertStablecoinHolding(
            UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal("500.0"), platformId),
        )
        val second = cryptoHoldingService.upsertStablecoinHolding(
            UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal("400.0"), platformId),
        )

        assertThat(first.id).isNotNull
        assertThat(first.holding).isEqualByComparingTo(BigDecimal("500.0"))
        assertThat(second.id).isEqualTo(first.id)
        assertThat(second.holding).isEqualByComparingTo(BigDecimal("400.0"))
        assertThat(cryptoHoldingRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should retrieve holding details with its platform`() {
        val entity = cryptoHoldingRepository.saveAndFlush(
            CryptoHoldingEntity(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                holding = BigDecimal("0.5"),
                platform = platformRepository.getReferenceById(platformId),
            )
        )

        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin"))
        } returns listOf(cryptoResponse("bitcoin", "Bitcoin", "BTC", stablecoin = false))

        val result = cryptoHoldingService.getHoldingById(entity.id!!)

        assertThat(result.id).isEqualTo(entity.id)
        assertThat(result.coinGeckoId).isEqualTo("bitcoin")
        assertThat(result.coinMarketCapId).isEqualTo(1L)
        assertThat(result.cryptoName).isEqualTo("Bitcoin")
        assertThat(result.cryptoTicker).isEqualTo("BTC")
        assertThat(result.cryptoImage).isNull()
        assertThat(result.holding).isEqualByComparingTo(BigDecimal("0.5"))
        assertThat(result.platformName).isEqualTo("BINANCE")
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin")) }
    }

    @Test
    fun `should keep balance unchanged when the same balance is set repeatedly`() {
        val command = UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal("400.0"), platformId)

        val first = cryptoHoldingService.upsertStablecoinHolding(command)
        val repeated = cryptoHoldingService.upsertStablecoinHolding(command)

        assertThat(repeated).isEqualTo(first)
        assertThat(cryptoHoldingRepository.findAll().single().holding).isEqualByComparingTo(BigDecimal("400.0"))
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
    fun `should create one row for concurrent first-time balance sets`() {
        val threadCount = 16
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(threadCount)
        val executor = Executors.newFixedThreadPool(threadCount)

        repeat(threadCount) { i ->
            executor.submit {
                try {
                    startLatch.await()
                    cryptoHoldingService.upsertStablecoinHolding(
                        UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal(i + 1), platformId),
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
        assertThat(rows.first().holding)
            .isGreaterThanOrEqualTo(BigDecimal.ONE)
            .isLessThanOrEqualTo(BigDecimal("16"))
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    fun `should serialize concurrent balance replacements on existing row`() {
        cryptoHoldingService.upsertStablecoinHolding(
            UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal("100.0"), platformId),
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
                        UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal("10.0"), platformId),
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
        assertThat(rows.first().holding).isEqualByComparingTo(BigDecimal("10.0"))
    }

    @Test
    fun `should roll back balance set when saveCrypto fails`() {
        every { cryptoServiceMock.saveCrypto(any(), any()) } throws ResponseStatusException(
            HttpStatus.BAD_REQUEST, "Symbol mismatch",
        )

        val exception = assertThrows<ResponseStatusException> {
            cryptoHoldingService.upsertStablecoinHolding(
                UpsertStablecoinHoldingCommand("tether", 825L, BigDecimal("100.0"), platformId),
            )
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(cryptoHoldingRepository.count()).isEqualTo(0)
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("duplicateHoldings")
    fun `should reject a holding that duplicates a crypto on the same platform`(
        scenario: String,
        coingeckoId: String,
        coinMarketCapId: Long,
        expectedIndex: String,
    ) {
        insertHolding("tether", 825L, platformId)

        val exception = assertThrows<DataIntegrityViolationException> {
            insertHolding(coingeckoId, coinMarketCapId, platformId)
        }

        val sqlException = generateSequence(exception.cause) { it.cause }
            .filterIsInstance<SQLException>()
            .first()

        assertThat(sqlException.sqlState).isEqualTo("23505")
        assertThat(sqlException.message).contains(expectedIndex)
    }

    @Test
    fun `should reject a holding that duplicates both ids on the same platform`() {
        insertHolding("tether", 825L, platformId)

        val exception = assertThrows<DataIntegrityViolationException> {
            insertHolding("tether", 825L, platformId)
        }

        val sqlException = generateSequence(exception.cause) { it.cause }
            .filterIsInstance<SQLException>()
            .first()

        assertThat(sqlException.sqlState).isEqualTo("23505")
    }

    @Test
    fun `should allow the same crypto on different platforms`() {
        val otherPlatformId = platformRepository.save(PlatformEntity("COINBASE", "CEX")).id!!

        insertHolding("tether", 825L, platformId)
        insertHolding("tether", 825L, otherPlatformId)

        assertThat(cryptoHoldingRepository.findAll()).hasSize(2)
    }

    @Test
    fun `should retrieve sellable and stablecoin holdings for the platform`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "bitcoin", 1L, BigDecimal("0.5"), platformId)
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("100"), platformId)

        every {
            cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "tether"))
        } returns listOf(
            cryptoResponse("bitcoin", "Bitcoin", "BTC", stablecoin = false),
            stablecoinResponse(),
        )

        val holdings = cryptoHoldingService.getTransactionHoldings(platformId)

        assertThat(holdings)
            .usingRecursiveAssertion()
            .isEqualTo(
                CryptoTransactionHoldings(
                    listOf(
                        CryptoTransactionHolding(
                            "bitcoin",
                            1L,
                            "Bitcoin",
                            "BTC",
                            BigDecimal("0.500000000000000000")
                        )
                    ),
                    listOf(
                        CryptoTransactionHolding(
                            "tether",
                            825L,
                            "Tether",
                            "USDT",
                            BigDecimal("100.000000000000000000")
                        )
                    )
                )
            )
        verify(exactly = 1) { cryptoServiceMock.retrieveAllByIds(setOf("bitcoin", "tether")) }
    }

    private fun insertHolding(coinGeckoId: String, coinMarketCapId: Long, platformId: UUID) {
        jdbcTemplate.update(
            """
                INSERT INTO holdings (id, coingecko_id, coinmarketcap_id, holding, platform_id)
                VALUES (?, ?, ?, ?, ?)
            """,
            UUID.randomUUID(),
            coinGeckoId,
            coinMarketCapId,
            BigDecimal("1"),
            platformId,
        )
    }

    companion object {

        @JvmStatic
        fun duplicateHoldings(): Stream<Arguments> = Stream.of(
            Arguments.of(
                "same coingecko id with a different coinmarketcap id",
                "tether",
                3408L,
                "idx_holdings_coingecko_platform",
            ),
            Arguments.of(
                "same coinmarketcap id with a different coingecko id",
                "usd-coin",
                825L,
                "idx_holdings_coinmarketcap_platform",
            ),
        )
    }

    private fun cryptoResponse(
        coingeckoId: String,
        name: String,
        symbol: String,
        stablecoin: Boolean
    ) = CryptoResponse(
        name = name,
        coingeckoId = coingeckoId,
        symbol = symbol,
        image = null,
        price = Price(usd = BigDecimal("1.00"), btc = null),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = stablecoin,
    )

    private fun stablecoinResponse() = CryptoResponse(
        name = "Tether",
        coingeckoId = "tether",
        symbol = "USDT",
        image = null,
        price = Price(usd = BigDecimal("1.00"), btc = null),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = true,
    )
}
