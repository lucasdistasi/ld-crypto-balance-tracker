package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.command.CryptoReference
import com.distasilucas.cryptobalancetracker.model.command.TransferCryptoCommand
import com.distasilucas.cryptobalancetracker.model.command.TransferFeeCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoTransactionIdempotencyRepository
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import org.springframework.http.HttpStatus
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.support.TransactionSynchronizationManager
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.UUID

@ActiveProfiles("postgres-test")
class CryptoTransferServicePostgresIntegrationTest : AbstractIntegrationTest(), PostgresContainerSupport {

    @Autowired
    private lateinit var cryptoTransferService: CryptoTransferService

    @Autowired
    private lateinit var cryptoHoldingService: CryptoHoldingService

    @Autowired
    private lateinit var cryptoHoldingRepository: CryptoHoldingRepository

    @Autowired
    private lateinit var idempotencyRepository: CryptoTransactionIdempotencyRepository

    @Autowired
    private lateinit var platformRepository: PlatformRepository

    @Autowired
    private lateinit var cacheManager: CacheManager

    @MockkBean
    private lateinit var cryptoServiceMock: CryptoService

    private lateinit var sourcePlatform: PlatformEntity
    private lateinit var targetPlatform: PlatformEntity
    private val bigDecimalComparator = Comparator<BigDecimal> { left, right -> left.compareTo(right) }

    @BeforeEach
    fun setUp() {
        cryptoHoldingRepository.deleteAll()
        idempotencyRepository.deleteAll()
        platformRepository.deleteAll()
        cacheManager.getCache(CRYPTO_TRANSACTION_HOLDINGS_CACHE)?.clear()
        sourcePlatform = platformRepository.save(PlatformEntity("COLD WALLET", "COLD_WALLET"))
        targetPlatform = platformRepository.save(PlatformEntity("EXCHANGE", "CEX"))

        every {
            cryptoServiceMock.retrieveCryptoByIds("ethereum", 1027L)
        } returns cryptoResponse("ethereum", "ETH")
    }

    @Test
    fun `should transfer net amount and merge destination holding when fee uses the transferred asset`() {
        insertHolding("ethereum", 1027L, "1.5", sourcePlatform)
        insertHolding("ethereum", 1027L, "2", targetPlatform)
        val sourceHoldingId = holdingId("ethereum", 1027L, sourcePlatform)

        cryptoTransferService.transfer(
            command(
                holdingId = sourceHoldingId,
                quantity = "1",
                sendFullQuantity = false,
                fee = fee("0.01", "ethereum", 1027L),
                key = "same-asset-fee-transfer",
            )
        )

        assertThat(cryptoHoldingRepository.findAllWithPlatform())
            .usingRecursiveComparison()
            .withComparatorForType(bigDecimalComparator, BigDecimal::class.java)
            .ignoringCollectionOrder()
            .ignoringFields("id")
            .isEqualTo(
                listOf(
                    CryptoHoldingEntity(
                        coinGeckoId = "ethereum",
                        coinMarketCapId = 1027L,
                        holding = BigDecimal("0.5"),
                        platform = sourcePlatform,
                    ),
                    CryptoHoldingEntity(
                        coinGeckoId = "ethereum",
                        coinMarketCapId = 1027L,
                        holding = BigDecimal("2.99"),
                        platform = targetPlatform,
                    ),
                )
            )
    }

    @Test
    fun `should debit separate fee holding and remove fully consumed source holdings`() {
        insertHolding("render-token", 5690L, "1", sourcePlatform)
        insertHolding("ethereum", 1027L, "0.01", sourcePlatform)
        insertHolding("render-token", 5690L, "0.4", targetPlatform)
        val sourceHoldingId = holdingId("render-token", 5690L, sourcePlatform)

        cryptoTransferService.transfer(
            command(
                holdingId = sourceHoldingId,
                quantity = "1",
                sendFullQuantity = false,
                fee = fee("0.01", "ethereum", 1027L),
                key = "separate-asset-fee-transfer",
            )
        )

        assertThat(cryptoHoldingRepository.findAllWithPlatform())
            .usingRecursiveComparison()
            .withComparatorForType(bigDecimalComparator, BigDecimal::class.java)
            .ignoringCollectionOrder()
            .ignoringFields("id")
            .isEqualTo(
                listOf(
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("1.4"),
                        platform = targetPlatform,
                    ),
                )
            )
    }

    @Test
    fun `should apply transfer only once when an identical idempotent request is retried`() {
        insertHolding("render-token", 5690L, "0.8", sourcePlatform)
        val sourceHoldingId = holdingId("render-token", 5690L, sourcePlatform)
        val command = command(
            holdingId = sourceHoldingId,
            quantity = "0.3",
            fee = null,
            key = "retryable-transfer",
        )

        cryptoTransferService.transfer(command)
        cryptoTransferService.transfer(command.copy(quantityToTransfer = BigDecimal("0.30")))

        assertThat(cryptoHoldingRepository.findAllWithPlatform())
            .usingRecursiveComparison()
            .withComparatorForType(bigDecimalComparator, BigDecimal::class.java)
            .ignoringCollectionOrder()
            .ignoringFields("id")
            .isEqualTo(
                listOf(
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("0.5"),
                        platform = sourcePlatform,
                    ),
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("0.3"),
                        platform = targetPlatform,
                    ),
                )
            )
        assertThat(idempotencyRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should reject idempotency key reuse with a different transfer`() {
        insertHolding("render-token", 5690L, "0.8", sourcePlatform)
        val sourceHoldingId = holdingId("render-token", 5690L, sourcePlatform)
        val command = command(
            holdingId = sourceHoldingId,
            quantity = "0.3",
            fee = null,
            key = "reused-transfer-key",
        )
        cryptoTransferService.transfer(command)

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransferService.transfer(command.copy(quantityToTransfer = BigDecimal("0.2")))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).contains("different transfer")
        assertThat(cryptoHoldingRepository.findAllWithPlatform())
            .usingRecursiveComparison()
            .withComparatorForType(bigDecimalComparator, BigDecimal::class.java)
            .ignoringCollectionOrder()
            .ignoringFields("id")
            .isEqualTo(
                listOf(
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("0.5"),
                        platform = sourcePlatform,
                    ),
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("0.3"),
                        platform = targetPlatform,
                    ),
                )
            )
    }

    @Test
    fun `should resolve fee asset metadata outside the balance transaction and preserve retry idempotency`() {
        insertHolding("render-token", 5690L, "1.5", sourcePlatform)
        insertHolding("ethereum", 1027L, "0.05", sourcePlatform)
        val sourceHoldingId = holdingId("render-token", 5690L, sourcePlatform)
        val command = command(
            holdingId = sourceHoldingId,
            quantity = "1",
            fee = fee("0.01", "ethereum", 1027L),
            key = "fee-resolution-outside-transaction",
        )

        every {
            cryptoServiceMock.retrieveCryptoByIds("ethereum", 1027L)
        } answers {
            assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse()
            cryptoResponse("ethereum", "ETH")
        }

        cryptoTransferService.transfer(command)
        cryptoTransferService.transfer(command.copy(quantityToTransfer = BigDecimal("1.0")))

        assertThat(cryptoHoldingRepository.findAllWithPlatform())
            .usingRecursiveComparison()
            .withComparatorForType(bigDecimalComparator, BigDecimal::class.java)
            .ignoringCollectionOrder()
            .ignoringFields("id")
            .isEqualTo(
                listOf(
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("0.5"),
                        platform = sourcePlatform,
                    ),
                    CryptoHoldingEntity(
                        coinGeckoId = "ethereum",
                        coinMarketCapId = 1027L,
                        holding = BigDecimal("0.04"),
                        platform = sourcePlatform,
                    ),
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("1"),
                        platform = targetPlatform,
                    ),
                )
            )
        verify(exactly = 1) { cryptoServiceMock.retrieveCryptoByIds("ethereum", 1027L) }
    }

    @Test
    fun `should roll back all balance changes when fee asset balance is insufficient`() {
        insertHolding("render-token", 5690L, "1.5", sourcePlatform)
        insertHolding("ethereum", 1027L, "0.005", sourcePlatform)
        val sourceHoldingId = holdingId("render-token", 5690L, sourcePlatform)

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransferService.transfer(
                command(
                    holdingId = sourceHoldingId,
                    quantity = "1",
                    fee = fee("0.01", "ethereum", 1027L),
                    key = "insufficient-fee-transfer",
                )
            )
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("Insufficient balance for crypto 'ethereum'")
        assertThat(cryptoHoldingRepository.findAllWithPlatform())
            .usingRecursiveComparison()
            .withComparatorForType(bigDecimalComparator, BigDecimal::class.java)
            .ignoringCollectionOrder()
            .ignoringFields("id")
            .isEqualTo(
                listOf(
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("1.5"),
                        platform = sourcePlatform,
                    ),
                    CryptoHoldingEntity(
                        coinGeckoId = "ethereum",
                        coinMarketCapId = 1027L,
                        holding = BigDecimal("0.005"),
                        platform = sourcePlatform,
                    ),
                )
            )
        assertThat(idempotencyRepository.count()).isZero()
    }

    @Test
    fun `should roll back when source balance is insufficient`() {
        insertHolding("render-token", 5690L, "0.5", sourcePlatform)
        insertHolding("render-token", 5690L, "0.2", targetPlatform)
        val sourceHoldingId = holdingId("render-token", 5690L, sourcePlatform)

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransferService.transfer(
                command(
                    holdingId = sourceHoldingId,
                    quantity = "0.75",
                    fee = null,
                    key = "insufficient-source-transfer",
                )
            )
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("Insufficient balance for crypto 'render-token'")
        assertThat(cryptoHoldingRepository.findAllWithPlatform())
            .usingRecursiveComparison()
            .withComparatorForType(bigDecimalComparator, BigDecimal::class.java)
            .ignoringCollectionOrder()
            .ignoringFields("id")
            .isEqualTo(
                listOf(
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("0.5"),
                        platform = sourcePlatform,
                    ),
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("0.2"),
                        platform = targetPlatform,
                    ),
                )
            )
        assertThat(idempotencyRepository.count()).isZero()
    }

    @Test
    fun `should roll back when separate fee asset has no holding on the source platform`() {
        insertHolding("render-token", 5690L, "1.5", sourcePlatform)
        insertHolding("render-token", 5690L, "0.4", targetPlatform)
        val sourceHoldingId = holdingId("render-token", 5690L, sourcePlatform)

        val exception = assertThrows<ResponseStatusException> {
            cryptoTransferService.transfer(
                command(
                    holdingId = sourceHoldingId,
                    quantity = "1",
                    fee = fee("0.01", "ethereum", 1027L),
                    key = "missing-fee-holding-transfer",
                )
            )
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("No balance for fee crypto 'ethereum'")
        assertThat(cryptoHoldingRepository.findAllWithPlatform())
            .usingRecursiveComparison()
            .withComparatorForType(bigDecimalComparator, BigDecimal::class.java)
            .ignoringCollectionOrder()
            .ignoringFields("id")
            .isEqualTo(
                listOf(
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("1.5"),
                        platform = sourcePlatform,
                    ),
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("0.4"),
                        platform = targetPlatform,
                    ),
                )
            )
        assertThat(idempotencyRepository.count()).isZero()
    }

    @Test
    fun `should evict source and target holdings caches after the transfer commits`() {
        insertHolding("render-token", 5690L, "0.8", sourcePlatform)
        insertHolding("render-token", 5690L, "0.2", targetPlatform)

        every {
            cryptoServiceMock.retrieveAllByIds(setOf("render-token"))
        } returns listOf(cryptoResponse("render-token", "RENDER"))

        assertThat(cryptoHoldingService.getTransactionHoldings(sourcePlatform.id!!).sellableHoldings.single().holding)
            .isEqualByComparingTo("0.8")
        assertThat(cryptoHoldingService.getTransactionHoldings(targetPlatform.id!!).sellableHoldings.single().holding)
            .isEqualByComparingTo("0.2")

        cryptoTransferService.transfer(
            command(
                holdingId = holdingId("render-token", 5690L, sourcePlatform),
                quantity = "0.3",
                fee = null,
                key = "cache-eviction-transfer",
            )
        )

        assertThat(cryptoHoldingService.getTransactionHoldings(sourcePlatform.id!!).sellableHoldings.single().holding)
            .isEqualByComparingTo("0.5")
        assertThat(cryptoHoldingService.getTransactionHoldings(targetPlatform.id!!).sellableHoldings.single().holding)
            .isEqualByComparingTo("0.5")
        assertThat(cryptoHoldingRepository.findAllWithPlatform())
            .usingRecursiveComparison()
            .withComparatorForType(bigDecimalComparator, BigDecimal::class.java)
            .ignoringCollectionOrder()
            .ignoringFields("id")
            .isEqualTo(
                listOf(
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("0.5"),
                        platform = sourcePlatform,
                    ),
                    CryptoHoldingEntity(
                        coinGeckoId = "render-token",
                        coinMarketCapId = 5690L,
                        holding = BigDecimal("0.5"),
                        platform = targetPlatform,
                    ),
                )
            )
    }

    private fun insertHolding(
        coinGeckoId: String,
        coinMarketCapId: Long,
        quantity: String,
        platform: PlatformEntity,
    ) {
        cryptoHoldingRepository.upsertHolding(
            UUID.randomUUID(),
            coinGeckoId,
            coinMarketCapId,
            BigDecimal(quantity),
            platform.id!!,
        )
    }

    private fun holdingId(
        coinGeckoId: String,
        coinMarketCapId: Long,
        platform: PlatformEntity,
    ) = cryptoHoldingRepository.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform(
        coinGeckoId,
        coinMarketCapId,
        platform,
    )!!.id!!

    private fun command(
        holdingId: UUID,
        quantity: String,
        sendFullQuantity: Boolean = false,
        fee: TransferFeeCommand?,
        key: String,
    ) = TransferCryptoCommand(
        idempotencyKey = key,
        holdingId = holdingId,
        targetPlatformId = targetPlatform.id!!,
        quantityToTransfer = BigDecimal(quantity),
        sendFullQuantity = sendFullQuantity,
        fee = fee,
    )

    private fun fee(amount: String, coinGeckoId: String, coinMarketCapId: Long) = TransferFeeCommand(
        amount = BigDecimal(amount),
        asset = CryptoReference(coinGeckoId, coinMarketCapId),
    )

    private fun cryptoResponse(coingeckoId: String, symbol: String) = CryptoResponse(
        name = coingeckoId,
        coingeckoId = coingeckoId,
        symbol = symbol,
        image = null,
        price = Price(usd = BigDecimal("1.00"), btc = null),
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        stablecoin = false,
    )
}
