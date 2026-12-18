package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.TransactionType
import com.distasilucas.cryptobalancetracker.model.command.CryptoReference
import com.distasilucas.cryptobalancetracker.model.command.RecordCryptoTransactionCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoTransactionIdempotencyRepository
import com.distasilucas.cryptobalancetracker.repository.OutboxRepository
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.test.context.ActiveProfiles
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.*
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@ActiveProfiles("postgres-test")
class CryptoTransactionServicePostgresIntegrationTest : AbstractIntegrationTest(), PostgresContainerSupport {

    @Autowired
    private lateinit var cryptoTransactionService: CryptoTransactionService

    @Autowired
    private lateinit var cryptoHoldingRepository: CryptoHoldingRepository

    @Autowired
    private lateinit var platformRepository: PlatformRepository

    @Autowired
    private lateinit var outboxRepository: OutboxRepository

    @Autowired
    private lateinit var cryptoTransactionIdempotencyRepository: CryptoTransactionIdempotencyRepository

    @MockkBean
    private lateinit var cryptoServiceMock: CryptoService

    private lateinit var platformId: UUID

    @BeforeEach
    fun setUp() {
        cryptoHoldingRepository.deleteAll()
        cryptoTransactionIdempotencyRepository.deleteAll()
        outboxRepository.deleteAll()
        platformRepository.deleteAll()
        platformId = platformRepository.save(PlatformEntity("BINANCE", "CEX")).id!!

        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoinResponse()
        every {
            cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L)
        } returns cryptoResponse("bitcoin", "Bitcoin", "BTC", stablecoin = false)
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
    }

    @Test
    fun `should apply buy and sell balances and persist transaction outbox events`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("100"), platformId)

        val bitcoin = cryptoResponse("bitcoin", "Bitcoin", "BTC", stablecoin = false)
            .copy(price = Price(usd = BigDecimal("50000"), btc = null))

        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns bitcoin
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit

        cryptoTransactionService.makeCEXTransaction(
            cexTransaction(
                TransactionType.BUY,
                baseQuantity = "3",
                quoteAmount = "1",
                occurredAt = LocalDateTime.of(2026, 10, 1, 12, 0),
            )
        )

        cryptoTransactionService.makeCEXTransaction(
            cexTransaction(
                TransactionType.SELL,
                baseQuantity = "3",
                quoteAmount = "5",
                occurredAt = LocalDateTime.of(2026, 10, 2, 12, 0),
            )
        )

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings.getValue("tether").holding).isEqualByComparingTo("104")
        assertThat(holdings).doesNotContainKey("bitcoin")

        val outboxEvents = outboxRepository.findAll()
        assertThat(outboxEvents).hasSize(2)
        assertThat(outboxEvents).allSatisfy { event ->
            assertThat(event.aggregateId).isEqualTo("bitcoin_BINANCE")
            assertThat(event.topic).isEqualTo("save-crypto-transaction-topic")
            assertThat(event.type).isEqualTo("CryptoTransactionCreated")
        }

        val buyPayload = outboxEvents.single { it.payload.contains("\"transactionType\": \"BUY\"") }.payload
        val sellPayload = outboxEvents.single { it.payload.contains("\"transactionType\": \"SELL\"") }.payload
        assertThat(buyPayload).contains("\"quantity\": 3", "\"unitPrice\": 50000")
        assertThat(sellPayload).contains("\"quantity\": 3", "\"unitPrice\": 50000")
    }

    @Test
    fun `should apply a transaction only once when the same idempotency key and request are retried`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("100"), platformId)
        val command = cexTransaction(
            TransactionType.BUY,
            baseQuantity = "0.01",
            quoteAmount = "10",
            idempotencyKey = "retryable-transaction-key",
        )

        cryptoTransactionService.makeCEXTransaction(command)
        cryptoTransactionService.makeCEXTransaction(command.copy(quoteAmount = BigDecimal("10.0")))

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings.getValue("bitcoin").holding).isEqualByComparingTo("0.01")
        assertThat(holdings.getValue("tether").holding).isEqualByComparingTo("90")
        assertThat(outboxRepository.count()).isEqualTo(1)
        assertThat(cryptoTransactionIdempotencyRepository.count()).isEqualTo(1)
        assertThat(outboxRepository.findAll().single().payload)
            .contains("\"idempotencyKey\": \"retryable-transaction-key\"")
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    fun `should apply concurrent requests with the same idempotency key only once`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("100"), platformId)
        val command = cexTransaction(
            TransactionType.BUY,
            baseQuantity = "0.01",
            quoteAmount = "10",
            idempotencyKey = "concurrent-transaction-key",
        )
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(2)
        val executor = Executors.newFixedThreadPool(2)

        val outcomes = List(2) {
            executor.submit<Boolean> {
                try {
                    startLatch.await()
                    cryptoTransactionService.makeCEXTransaction(command)
                    true
                } catch (_: Exception) {
                    false
                } finally {
                    doneLatch.countDown()
                }
            }
        }

        startLatch.countDown()
        assertThat(doneLatch.await(30, TimeUnit.SECONDS)).isTrue()
        executor.shutdown()
        assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue()
        assertThat(outcomes.map { it.get() }).containsExactly(true, true)

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings.getValue("bitcoin").holding).isEqualByComparingTo("0.01")
        assertThat(holdings.getValue("tether").holding).isEqualByComparingTo("90")
        assertThat(outboxRepository.count()).isEqualTo(1)
        assertThat(cryptoTransactionIdempotencyRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should reject reuse of an idempotency key with a different request`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("100"), platformId)
        val command = cexTransaction(
            TransactionType.BUY,
            baseQuantity = "0.01",
            quoteAmount = "10",
            idempotencyKey = "reused-transaction-key",
        )

        cryptoTransactionService.makeCEXTransaction(command)

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command.copy(baseQuantity = BigDecimal("0.02")))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).contains("different transaction")

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings.getValue("bitcoin").holding).isEqualByComparingTo("0.01")
        assertThat(holdings.getValue("tether").holding).isEqualByComparingTo("90")
        assertThat(outboxRepository.count()).isEqualTo(1)
        assertThat(cryptoTransactionIdempotencyRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should release idempotency key when transaction rolls back`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("5"), platformId)
        val command = cexTransaction(
            TransactionType.BUY,
            baseQuantity = "0.01",
            quoteAmount = "10",
            idempotencyKey = "retry-after-failure-key",
        )

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(cryptoTransactionIdempotencyRepository.count()).isZero()
        assertThat(outboxRepository.count()).isZero()

        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("5"), platformId)
        cryptoTransactionService.makeCEXTransaction(command)

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings).containsOnlyKeys("bitcoin")
        assertThat(holdings.getValue("bitcoin").holding).isEqualByComparingTo("0.01")
        assertThat(outboxRepository.count()).isEqualTo(1)
        assertThat(cryptoTransactionIdempotencyRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should partially sell bitcoin and create a tether holding when none exists`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "bitcoin", 1L, BigDecimal("1"), platformId)

        cryptoTransactionService.makeCEXTransaction(
            cexTransaction(TransactionType.SELL, baseQuantity = "0.25", quoteAmount = "10"),
        )

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings).containsOnlyKeys("bitcoin", "tether")
        assertThat(holdings.getValue("bitcoin").holding).isEqualByComparingTo("0.75")
        assertThat(holdings.getValue("tether").holding).isEqualByComparingTo("10")
        assertThat(outboxRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should buy bitcoin when none is held and decrease the existing tether holding`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("1000"), platformId)

        cryptoTransactionService.makeCEXTransaction(
            cexTransaction(TransactionType.BUY, baseQuantity = "0.01", quoteAmount = "100"),
        )

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings).containsOnlyKeys("bitcoin", "tether")
        assertThat(holdings.getValue("bitcoin").holding).isEqualByComparingTo("0.01")
        assertThat(holdings.getValue("tether").holding).isEqualByComparingTo("900")
        assertThat(outboxRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should add to an existing bitcoin holding when buying more`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "bitcoin", 1L, BigDecimal("0.02"), platformId)
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("100"), platformId)

        cryptoTransactionService.makeCEXTransaction(
            cexTransaction(TransactionType.BUY, baseQuantity = "0.01", quoteAmount = "25"),
        )

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings).containsOnlyKeys("bitcoin", "tether")
        assertThat(holdings.getValue("bitcoin").holding).isEqualByComparingTo("0.03")
        assertThat(holdings.getValue("tether").holding).isEqualByComparingTo("75")
        assertThat(outboxRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should remove tether holding when a buy spends its entire balance`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("100"), platformId)

        cryptoTransactionService.makeCEXTransaction(
            cexTransaction(TransactionType.BUY, baseQuantity = "0.01", quoteAmount = "100"),
        )

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings).containsOnlyKeys("bitcoin")
        assertThat(holdings.getValue("bitcoin").holding).isEqualByComparingTo("0.01")
        assertThat(outboxRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should reject a buy when no tether holding exists`() {
        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(
                cexTransaction(TransactionType.BUY, baseQuantity = "0.01", quoteAmount = "10"),
            )
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("No balance for crypto 'tether'")
        assertThat(cryptoHoldingRepository.findAll()).isEmpty()
        assertThat(outboxRepository.count()).isZero()
    }

    @Test
    fun `should roll back tether credit when selling more bitcoin than held`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "bitcoin", 1L, BigDecimal("0.5"), platformId)

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(
                cexTransaction(TransactionType.SELL, baseQuantity = "0.6", quoteAmount = "20"),
            )
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("Insufficient balance for crypto 'bitcoin'")
        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings).containsOnlyKeys("bitcoin")
        assertThat(holdings.getValue("bitcoin").holding).isEqualByComparingTo("0.5")
        assertThat(outboxRepository.count()).isZero()
    }

    @Test
    fun `should create a new stablecoin holding using the validated crypto metadata ID on sell`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "bitcoin", 1L, BigDecimal("2"), platformId)
        val stablecoin = stablecoinResponse()

        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin
        every {
            cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L)
        } returns cryptoResponse("bitcoin", "Bitcoin", "BTC", stablecoin = false)
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit

        cryptoTransactionService.makeCEXTransaction(
            cexTransaction(
                TransactionType.SELL, baseQuantity = "2", quoteAmount = "50",
                occurredAt = LocalDateTime.of(2026, 10, 2, 12, 0),
            ),
        )

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings).doesNotContainKey("bitcoin")
        assertThat(holdings.getValue("tether").coinMarketCapId).isEqualTo(825L)
        assertThat(holdings.getValue("tether").holding).isEqualByComparingTo("50")
        verify(exactly = 1) { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) }
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    fun `should serialize concurrent sales against the same crypto holding`() {
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "bitcoin", 1L, BigDecimal("1.0"), platformId)
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "tether", 825L, BigDecimal("100"), platformId)
        cryptoHoldingRepository.upsertHolding(UUID.randomUUID(), "usd-coin", 3408L, BigDecimal("100"), platformId)

        every {
            cryptoServiceMock.retrieveCryptoByIds("usd-coin", 3408L)
        } returns cryptoResponse("usd-coin", "USD Coin", "USDC", stablecoin = true)
        every {
            cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L)
        } returns cryptoResponse("bitcoin", "Bitcoin", "BTC", stablecoin = false)
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoServiceMock.saveCrypto("usd-coin", 3408L) } returns Unit

        val commands = listOf(
            sellCommand("tether", 825L, "0.6", "0.8"),
            sellCommand("usd-coin", 3408L, "0.4", "0.7"),
        )
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(commands.size)
        val executor = Executors.newFixedThreadPool(commands.size)

        val outcomes = commands.map { command ->
            executor.submit<Boolean> {
                try {
                    startLatch.await()
                    cryptoTransactionService.makeCEXTransaction(command)
                    true
                } catch (_: ResponseStatusException) {
                    false
                } finally {
                    doneLatch.countDown()
                }
            }
        }

        startLatch.countDown()
        assertThat(doneLatch.await(30, TimeUnit.SECONDS)).isTrue()
        executor.shutdown()
        assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue()
        assertThat(outcomes.map { it.get() }).containsExactlyInAnyOrder(true, true)

        val holdings = cryptoHoldingRepository.findAll().associateBy { it.coinGeckoId }
        assertThat(holdings).doesNotContainKey("bitcoin")
        assertThat(holdings.getValue("tether").holding).isEqualByComparingTo("100.8")
        assertThat(holdings.getValue("usd-coin").holding).isEqualByComparingTo("100.7")
        assertThat(outboxRepository.count()).isEqualTo(2)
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

    private fun sellCommand(
        stablecoinCoinGeckoId: String,
        stablecoinCoinMarketCapId: Long,
        baseQuantity: String,
        quoteAmount: String,
    ) = cexTransaction(
        TransactionType.SELL,
        baseQuantity = baseQuantity,
        quoteAmount = quoteAmount,
        occurredAt = LocalDateTime.of(2026, 10, 3, 12, 0),
        stablecoin = CryptoReference(stablecoinCoinGeckoId, stablecoinCoinMarketCapId),
    )

    private fun cexTransaction(
        transactionType: TransactionType,
        baseQuantity: String,
        quoteAmount: String,
        occurredAt: LocalDateTime = LocalDateTime.of(2026, 10, 4, 12, 0),
        stablecoin: CryptoReference = CryptoReference("tether", 825L),
        idempotencyKey: String = "integration-${System.nanoTime()}",
    ) = RecordCryptoTransactionCommand(
        idempotencyKey = idempotencyKey,
        crypto = CryptoReference("bitcoin", 1L),
        baseQuantity = BigDecimal(baseQuantity),
        platformId = platformId,
        quoteAmount = BigDecimal(quoteAmount),
        unitPrice = BigDecimal("50000"),
        occurredAt = occurredAt,
        side = transactionType,
        stablecoin = stablecoin,
        fee = null,
    )
}
