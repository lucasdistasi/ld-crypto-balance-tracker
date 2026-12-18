package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.config.KafkaTopicsProperties
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.TransactionType
import com.distasilucas.cryptobalancetracker.model.command.CryptoReference
import com.distasilucas.cryptobalancetracker.model.command.FeeCommand
import com.distasilucas.cryptobalancetracker.model.command.RecordCryptoTransactionCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoTransaction
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoTransactionIdempotencyRepository
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.Optional
import java.util.UUID

class CryptoTransactionServiceTest {

    private val platformServiceMock = mockk<PlatformService>()
    private val cryptoServiceMock = mockk<CryptoService>()
    private val cryptoHoldingRepositoryMock = mockk<CryptoHoldingRepository>()
    private val cryptoTransactionIdempotencyRepositoryMock = mockk<CryptoTransactionIdempotencyRepository>()
    private val outboxPublisherServiceMock = mockk<OutboxPublisherService>()
    private val cryptoTransactionService = CryptoTransactionService(
        platformServiceMock,
        cryptoServiceMock,
        cryptoHoldingRepositoryMock,
        cryptoTransactionIdempotencyRepositoryMock,
        outboxPublisherServiceMock,
        KafkaTopicsProperties(),
    )

    init {
        every { cryptoTransactionIdempotencyRepositoryMock.insertIfAbsent(any(), any()) } returns 1
    }

    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
    private val platform = PlatformEntity(platformId, "BINANCE", "CEX")

    @Test
    fun `should buy using quoteAmount and store unitPrice from command in the outbox event`() {
        val crypto = cryptoResponse(
            stablecoin = false,
            coingeckoId = "bitcoin",
            name = "Bitcoin",
            symbol = "BTC",
        )
        val stablecoin = cryptoResponse(stablecoin = true)
        val command = RecordCryptoTransactionCommand(
            idempotencyKey = "service-test-key",
            crypto = CryptoReference("bitcoin", 1L),
            stablecoin = CryptoReference("tether", 825L),
            baseQuantity = BigDecimal("3"),
            quoteAmount = BigDecimal("150000"),
            unitPrice = BigDecimal("50000"),
            platformId = platformId,
            occurredAt = LocalDateTime.of(2025, 6, 15, 10, 30),
            side = TransactionType.BUY,
            fee = null,
        )
        val eventSlot = slot<CryptoTransaction>()
        val currencyHolding = holding("tether", 825L, "200000")

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns crypto
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        every {
            cryptoHoldingRepositoryMock.findHoldingForUpdate("tether", 825L, platformId)
        } returns currencyHolding
        every {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "bitcoin", 1L, BigDecimal("3"), platformId)
        } returns Unit
        every {
            outboxPublisherServiceMock.publishOutboxEvent(
                "bitcoin_BINANCE", "save-crypto-transaction-topic", "CryptoTransactionCreated", capture(eventSlot),
            )
        } returns Unit

        cryptoTransactionService.makeCEXTransaction(command)

        assertThat(currencyHolding.holding).isEqualByComparingTo("50000")
        assertThat(eventSlot.captured.quantity).isEqualByComparingTo("3")
        assertThat(eventSlot.captured.unitPrice).isEqualByComparingTo("50000")
        assertThat(eventSlot.captured.cryptoFee).isNull()
        assertThat(eventSlot.captured.currency).isEqualTo("tether")
        assertThat(eventSlot.captured.idempotencyKey).isEqualTo(command.idempotencyKey)
        verifyOrder {
            cryptoTransactionIdempotencyRepositoryMock.insertIfAbsent(command.idempotencyKey, any())
            platformServiceMock.getCEXPlatformOrThrow(platformId)
            cryptoServiceMock.retrieveCryptoByIds("tether", 825L)
            cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L)
            cryptoServiceMock.saveCrypto("bitcoin", 1L)
            cryptoServiceMock.saveCrypto("tether", 825L)
            cryptoHoldingRepositoryMock.findHoldingForUpdate("tether", 825L, platformId)
            cryptoHoldingRepositoryMock.upsertHolding(any(), "bitcoin", 1L, BigDecimal("3"), platformId)
            outboxPublisherServiceMock.publishOutboxEvent(
                "bitcoin_BINANCE", "save-crypto-transaction-topic", "CryptoTransactionCreated", any(),
            )
        }
    }

    @Test
    fun `should deduct fee from crypto received on a BUY when deductedFromReceivedAmount is true`() {
        val crypto = cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC")
        val stablecoin = cryptoResponse(stablecoin = true)
        val fee = FeeCommand(
            amount = BigDecimal("0.1"),
            asset = CryptoReference("bitcoin", 1L),
            deductedFromReceivedAmount = true,
        )
        val command = transactionCommand(
            baseQuantity = BigDecimal("3"),
            quoteAmount = BigDecimal("150000"),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.BUY,
            fee = fee,
        )
        val currencyHolding = holding("tether", 825L, "200000")

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns crypto
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        every {
            cryptoHoldingRepositoryMock.findHoldingForUpdate("tether", 825L, platformId)
        } returns currencyHolding
        // Crypto received = baseQuantity - fee.amount = 3 - 0.1 = 2.9
        every {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "bitcoin", 1L, BigDecimal("2.9"), platformId)
        } returns Unit
        every {
            outboxPublisherServiceMock.publishOutboxEvent(any(), any(), any(), any())
        } returns Unit

        cryptoTransactionService.makeCEXTransaction(command)

        // Stablecoin deducted by full quoteAmount (150000)
        assertThat(currencyHolding.holding).isEqualByComparingTo("50000")
        verify(exactly = 1) {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "bitcoin", 1L, BigDecimal("2.9"), platformId)
        }
    }

    @Test
    fun `should deduct fee from stablecoin received on a SELL when deductedFromReceivedAmount is true`() {
        val crypto = cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC")
        val stablecoin = cryptoResponse(stablecoin = true)
        val fee = FeeCommand(
            amount = BigDecimal("10"),
            asset = CryptoReference("tether", 825L),
            deductedFromReceivedAmount = true,
        )
        val command = transactionCommand(
            baseQuantity = BigDecimal("1"),
            quoteAmount = BigDecimal("50000"),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.SELL,
            fee = fee,
        )
        val cryptoHolding = holding("bitcoin", 1L, "1")

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns crypto
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        // Stablecoin received = quoteAmount - fee.amount = 50000 - 10 = 49990
        every {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "tether", 825L, BigDecimal("49990"), platformId)
        } returns Unit
        every {
            cryptoHoldingRepositoryMock.findHoldingForUpdate("bitcoin", 1L, platformId)
        } returns cryptoHolding
        every { cryptoHoldingRepositoryMock.delete(cryptoHolding) } returns Unit
        every {
            outboxPublisherServiceMock.publishOutboxEvent(any(), any(), any(), any())
        } returns Unit

        cryptoTransactionService.makeCEXTransaction(command)

        verify(exactly = 1) {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "tether", 825L, BigDecimal("49990"), platformId)
        }
        // Bitcoin holding fully consumed (1 - 1 = 0 → deleted)
        verify(exactly = 1) { cryptoHoldingRepositoryMock.delete(cryptoHolding) }
    }

    @Test
    fun `should not adjust holdings when deductedFromReceivedAmount is false`() {
        val crypto = cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC")
        val stablecoin = cryptoResponse(stablecoin = true)
        val fee = FeeCommand(
            amount = BigDecimal("0.1"),
            asset = CryptoReference("bitcoin", 1L),
            deductedFromReceivedAmount = false,
        )
        val command = transactionCommand(
            baseQuantity = BigDecimal("3"),
            quoteAmount = BigDecimal("150000"),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.BUY,
            fee = fee,
        )
        val currencyHolding = holding("tether", 825L, "200000")

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns crypto
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        every {
            cryptoHoldingRepositoryMock.findHoldingForUpdate("tether", 825L, platformId)
        } returns currencyHolding
        // Full baseQuantity credited (fee is not deducted)
        every {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "bitcoin", 1L, BigDecimal("3"), platformId)
        } returns Unit
        every {
            outboxPublisherServiceMock.publishOutboxEvent(any(), any(), any(), any())
        } returns Unit

        cryptoTransactionService.makeCEXTransaction(command)

        verify(exactly = 1) {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "bitcoin", 1L, BigDecimal("3"), platformId)
        }
    }

    @Test
    fun `should reject BUY when fee asset does not match the received asset (baseAsset)`() {
        val crypto = cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC")
        val stablecoin = cryptoResponse(stablecoin = true)
        // Fee is in tether but BUY receives bitcoin
        val fee = FeeCommand(
            amount = BigDecimal("0.1"),
            asset = CryptoReference("tether", 825L),
            deductedFromReceivedAmount = true,
        )
        val command = transactionCommand(
            baseQuantity = BigDecimal("3"),
            quoteAmount = BigDecimal("150000"),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.BUY,
            fee = fee,
        )

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns crypto

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("Fee asset does not match the received asset")
        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.upsertHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should reject SELL when fee asset does not match the received asset (quoteAsset)`() {
        val crypto = cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC")
        val stablecoin = cryptoResponse(stablecoin = true)
        // Fee is in bitcoin but SELL receives tether
        val fee = FeeCommand(
            amount = BigDecimal("0.001"),
            asset = CryptoReference("bitcoin", 1L),
            deductedFromReceivedAmount = true,
        )
        val command = transactionCommand(
            baseQuantity = BigDecimal("1"),
            quoteAmount = BigDecimal("50000"),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.SELL,
            fee = fee,
        )

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns crypto

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("Fee asset does not match the received asset")
        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.upsertHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should reject a buy with insufficient stablecoin balance`() {
        val stablecoin = cryptoResponse(stablecoin = true)
        val bitcoin = cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC")
        val stablecoinHolding = holding("tether", 825L, "1")
        val command = transactionCommand(
            baseQuantity = BigDecimal.ONE,
            quoteAmount = BigDecimal("2"),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.BUY,
        )

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns bitcoin
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        every {
            cryptoHoldingRepositoryMock.findHoldingForUpdate("tether", 825L, platformId)
        } returns stablecoinHolding

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("Insufficient balance for crypto 'tether'")
        assertThat(stablecoinHolding.holding).isEqualByComparingTo("1")
        verify(exactly = 0) { cryptoHoldingRepositoryMock.upsertHolding(any(), any(), any(), any(), any()) }
        verify(exactly = 0) { outboxPublisherServiceMock.publishOutboxEvent(any(), any(), any(), any()) }
        verifyOrder {
            cryptoTransactionIdempotencyRepositoryMock.insertIfAbsent(command.idempotencyKey, any())
            cryptoServiceMock.saveCrypto("bitcoin", 1L)
            cryptoServiceMock.saveCrypto("tether", 825L)
            cryptoHoldingRepositoryMock.findHoldingForUpdate("tether", 825L, platformId)
        }
    }

    @Test
    fun `should propagate stablecoin not found before locking holdings`() {
        val command = transactionCommand(
            baseQuantity = BigDecimal.ONE,
            quoteAmount = BigDecimal.ONE,
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.SELL,
        )

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every {
            cryptoServiceMock.retrieveCryptoByIds("tether", 825L)
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Crypto with id 'tether' not found")

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findHoldingForUpdate(any(), any(), any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.upsertHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should reject an existing non-stablecoin before locking holdings`() {
        val command = transactionCommand(
            baseQuantity = BigDecimal.ONE,
            quoteAmount = BigDecimal.ONE,
            stablecoin = CryptoReference("bitcoin", 1L),
            side = TransactionType.SELL,
        )

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every {
            cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L)
        } returns cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC")

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("is not a stablecoin")
        verify(exactly = 0) { cryptoHoldingRepositoryMock.findHoldingForUpdate(any(), any(), any()) }
        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
    }

    @Test
    fun `should reject a transaction whose base asset is a stablecoin`() {
        val stablecoin = cryptoResponse(stablecoin = true)
        val command = transactionCommand(
            baseQuantity = BigDecimal("1"),
            quoteAmount = BigDecimal("50000"),
            crypto = CryptoReference("tether", 825L),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.BUY,
        )

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("is a stablecoin")
        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.upsertHolding(any(), any(), any(), any(), any()) }
        verify(exactly = 0) { outboxPublisherServiceMock.publishOutboxEvent(any(), any(), any(), any()) }
    }

    @Test
    fun `should propagate platform not found before retrieving crypto metadata`() {
        val command = transactionCommand(
            baseQuantity = BigDecimal("1"),
            quoteAmount = BigDecimal("50000"),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.BUY,
        )

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } throws ResponseStatusException(
            HttpStatus.NOT_FOUND, "Platform with id $platformId not found",
        )

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        verify(exactly = 0) { cryptoServiceMock.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { cryptoServiceMock.saveCrypto(any(), any()) }
        verify(exactly = 0) { cryptoHoldingRepositoryMock.upsertHolding(any(), any(), any(), any(), any()) }
        verify(exactly = 0) { outboxPublisherServiceMock.publishOutboxEvent(any(), any(), any(), any()) }
    }

    @Test
    fun `should reject an idempotency key that is still being processed`() {
        val command = transactionCommand(
            baseQuantity = BigDecimal("1"),
            quoteAmount = BigDecimal("50000"),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.BUY,
        )

        every { cryptoTransactionIdempotencyRepositoryMock.insertIfAbsent(any(), any()) } returns 0
        every {
            cryptoTransactionIdempotencyRepositoryMock.findById(any())
        } returns Optional.empty()

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).contains("already being processed")
        verify(exactly = 0) { platformServiceMock.getCEXPlatformOrThrow(any()) }
        verify(exactly = 0) { cryptoServiceMock.retrieveCryptoByIds(any(), any()) }
        verify(exactly = 0) { outboxPublisherServiceMock.publishOutboxEvent(any(), any(), any(), any()) }
    }

    @Test
    fun `should not deduct the fee from the stablecoin received on a SELL when deductedFromReceivedAmount is false`() {
        val crypto = cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC")
        val stablecoin = cryptoResponse(stablecoin = true)
        val fee = FeeCommand(
            amount = BigDecimal("10"),
            asset = CryptoReference("tether", 825L),
            deductedFromReceivedAmount = false,
        )
        val command = transactionCommand(
            baseQuantity = BigDecimal("1"),
            quoteAmount = BigDecimal("50000"),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.SELL,
            fee = fee,
        )
        val cryptoHolding = holding("bitcoin", 1L, "5")

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns crypto
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        // Fee is not deducted: the stablecoin received is the full quoteAmount (50000)
        every {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "tether", 825L, BigDecimal("50000"), platformId)
        } returns Unit
        every {
            cryptoHoldingRepositoryMock.findHoldingForUpdate("bitcoin", 1L, platformId)
        } returns cryptoHolding
        every {
            outboxPublisherServiceMock.publishOutboxEvent(any(), any(), any(), any())
        } returns Unit

        cryptoTransactionService.makeCEXTransaction(command)

        verify(exactly = 1) {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "tether", 825L, BigDecimal("50000"), platformId)
        }
        verify(exactly = 0) {
            cryptoHoldingRepositoryMock.upsertHolding(any(), "tether", 825L, BigDecimal("49990"), platformId)
        }
        // Partial sell: the remaining bitcoin holding is reduced, not deleted
        assertThat(cryptoHolding.holding).isEqualByComparingTo("4")
        verify(exactly = 0) { cryptoHoldingRepositoryMock.delete(any()) }
    }

    @Test
    fun `should reject a buy when the fee deducted from the received amount exceeds the base quantity`() {
        val crypto = cryptoResponse(stablecoin = false, coingeckoId = "bitcoin", name = "Bitcoin", symbol = "BTC")
        val stablecoin = cryptoResponse(stablecoin = true)
        // Fee charged in the base asset (bitcoin) is larger than the base quantity being bought
        val fee = FeeCommand(
            amount = BigDecimal("2"),
            asset = CryptoReference("bitcoin", 1L),
            deductedFromReceivedAmount = true,
        )
        val command = transactionCommand(
            baseQuantity = BigDecimal("1"),
            quoteAmount = BigDecimal("100"),
            stablecoin = CryptoReference("tether", 825L),
            side = TransactionType.BUY,
            fee = fee,
        )
        val stablecoinHolding = holding("tether", 825L, "100000")
        val cryptoHolding = holding("bitcoin", 1L, "0.5")

        every { platformServiceMock.getCEXPlatformOrThrow(platformId) } returns platform
        every { cryptoServiceMock.retrieveCryptoByIds("tether", 825L) } returns stablecoin
        every { cryptoServiceMock.retrieveCryptoByIds("bitcoin", 1L) } returns crypto
        every { cryptoServiceMock.saveCrypto("bitcoin", 1L) } returns Unit
        every { cryptoServiceMock.saveCrypto("tether", 825L) } returns Unit
        every {
            cryptoHoldingRepositoryMock.findHoldingForUpdate("tether", 825L, platformId)
        } returns stablecoinHolding
        every {
            cryptoHoldingRepositoryMock.findHoldingForUpdate("bitcoin", 1L, platformId)
        } returns cryptoHolding
        every {
            outboxPublisherServiceMock.publishOutboxEvent(any(), any(), any(), any())
        } returns Unit

        // Crypto received = baseQuantity - fee.amount = 1 - 2 = -1, which cannot be credited
        val exception = assertThrows<ResponseStatusException> {
            cryptoTransactionService.makeCEXTransaction(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("Insufficient balance for crypto 'bitcoin'")
        verify(exactly = 0) { outboxPublisherServiceMock.publishOutboxEvent(any(), any(), any(), any()) }
    }

    private fun transactionCommand(
        baseQuantity: BigDecimal,
        quoteAmount: BigDecimal,
        stablecoin: CryptoReference,
        side: TransactionType,
        fee: FeeCommand? = null,
        crypto: CryptoReference = CryptoReference("bitcoin", 1L),
    ) = RecordCryptoTransactionCommand(
        idempotencyKey = "service-test-key",
        crypto = crypto,
        stablecoin = stablecoin,
        baseQuantity = baseQuantity,
        quoteAmount = quoteAmount,
        unitPrice = BigDecimal("50000"),
        platformId = platformId,
        occurredAt = LocalDateTime.of(2025, 6, 15, 10, 30),
        side = side,
        fee = fee,
    )

    private fun holding(
        coinGeckoId: String,
        coinMarketCapId: Long,
        quantity: String,
    ) = CryptoHoldingEntity(
        coinGeckoId = coinGeckoId,
        coinMarketCapId = coinMarketCapId,
        holding = BigDecimal(quantity),
        platform = platform,
    )

    private fun cryptoResponse(
        stablecoin: Boolean,
        coingeckoId: String = "tether",
        name: String = "Tether",
        symbol: String = "USDT",
    ) = CryptoResponse(
        name = name,
        coingeckoId = coingeckoId,
        symbol = symbol,
        image = null,
        price = Price(usd = BigDecimal("1.00"), btc = null),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = stablecoin,
    )
}
