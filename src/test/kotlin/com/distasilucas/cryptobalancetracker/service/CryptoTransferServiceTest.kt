package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.command.CryptoReference
import com.distasilucas.cryptobalancetracker.model.command.TransferCryptoCommand
import com.distasilucas.cryptobalancetracker.model.command.TransferFeeCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoTransactionIdempotencyRepository
import com.distasilucas.cryptobalancetracker.repository.TransferSourceReference
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.cache.CacheManager
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.*

class CryptoTransferServiceTest {

    private val platformService = mockk<PlatformService>()
    private val cryptoService = mockk<CryptoService>()
    private val holdingRepository = mockk<CryptoHoldingRepository>()
    private val idempotencyRepository = mockk<CryptoTransactionIdempotencyRepository>()
    private val cacheManager = mockk<CacheManager>(relaxed = true)
    private val service = CryptoTransferService(
        platformService,
        cryptoService,
        holdingRepository,
        idempotencyRepository,
        cacheManager,
    )

    private val sourcePlatformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
    private val targetPlatformId = UUID.fromString("223e4567-e89b-12d3-a456-426614174000")
    private val sourceHoldingId = UUID.fromString("323e4567-e89b-12d3-a456-426614174000")
    private val sourcePlatform = PlatformEntity(sourcePlatformId, "COLD WALLET", "COLD_WALLET")
    private val targetPlatform = PlatformEntity(targetPlatformId, "EXCHANGE", "CEX")

    init {
        every { idempotencyRepository.insertIfAbsent(any(), any()) } returns 1
    }

    @Test
    fun `should deduct same-asset fee from the entered quantity when sendFullQuantity is false`() {
        val source = holding(sourceHoldingId, "ethereum", 1027L, "1.5", sourcePlatform)
        val destination = holding(UUID.randomUUID(), "ethereum", 1027L, "2", targetPlatform)
        val command = command(
            quantity = "1",
            sendFullQuantity = false,
            fee = fee("0.01", "ethereum", 1027L),
        )
        stubHoldings(source, destination)

        every { cryptoService.retrieveCryptoByIds("ethereum", 1027L) } returns cryptoResponse("ethereum")

        service.transfer(command)

        assertThat(source.holding).isEqualByComparingTo("0.5")
        assertThat(destination.holding).isEqualByComparingTo("2.99")
        verify(exactly = 0) { holdingRepository.delete(any()) }
        verify(exactly = 0) { holdingRepository.upsertHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should debit quantity and same-asset fee and create destination holding when sendFullQuantity is true`() {
        val source = holding(sourceHoldingId, "ethereum", 1027L, "1.01", sourcePlatform)
        val command = command(
            quantity = "1",
            sendFullQuantity = true,
            fee = fee("0.01", "ethereum", 1027L),
        )
        stubHoldings(source)

        every { cryptoService.retrieveCryptoByIds("ethereum", 1027L) } returns cryptoResponse("ethereum")
        justRun { holdingRepository.delete(source) }
        every {
            holdingRepository.upsertHolding(any(), "ethereum", 1027L, BigDecimal("1"), targetPlatformId)
        } returns Unit

        service.transfer(command)

        verify(exactly = 1) { holdingRepository.delete(source) }
        verify(exactly = 1) {
            holdingRepository.upsertHolding(any(), "ethereum", 1027L, BigDecimal("1"), targetPlatformId)
        }
    }

    @Test
    fun `should debit a separate fee asset and transfer the entered quantity regardless of the toggle`() {
        val source = holding(sourceHoldingId, "render-token", 5690L, "1.5", sourcePlatform)
        val feeHolding = holding(UUID.randomUUID(), "ethereum", 1027L, "0.05", sourcePlatform)
        val destination = holding(UUID.randomUUID(), "render-token", 5690L, "2", targetPlatform)
        val command = command(
            quantity = "1",
            sendFullQuantity = false,
            fee = fee("0.01", "ethereum", 1027L),
        )
        stubHoldings(source, feeHolding, destination)

        every { cryptoService.retrieveCryptoByIds("ethereum", 1027L) } returns cryptoResponse("ethereum")

        service.transfer(command)

        assertThat(source.holding).isEqualByComparingTo("0.5")
        assertThat(feeHolding.holding).isEqualByComparingTo("0.04")
        assertThat(destination.holding).isEqualByComparingTo("3")
        verify(exactly = 0) { holdingRepository.delete(any()) }
    }

    @Test
    fun `should transfer without a fee when fee is omitted`() {
        val source = holding(sourceHoldingId, "render-token", 5690L, "0.8", sourcePlatform)
        val command = command(quantity = "0.3", fee = null)
        stubHoldings(source)

        every {
            holdingRepository.upsertHolding(any(), "render-token", 5690L, BigDecimal("0.3"), targetPlatformId)
        } returns Unit

        service.transfer(command)

        assertThat(source.holding).isEqualByComparingTo("0.5")
        verify(exactly = 1) {
            holdingRepository.upsertHolding(any(), "render-token", 5690L, BigDecimal("0.3"), targetPlatformId)
        }
        verify(exactly = 0) { cryptoService.retrieveCryptoByIds(any(), any()) }
    }

    @Test
    fun `should reject a fee greater than quantity when paid in the transferred asset`() {
        val source = holding(sourceHoldingId, "ethereum", 1027L, "10", sourcePlatform)
        val command = command(
            quantity = "0.01",
            sendFullQuantity = false,
            fee = fee("0.02", "ethereum", 1027L),
        )
        stubHoldings(source)

        every { cryptoService.retrieveCryptoByIds("ethereum", 1027L) } returns cryptoResponse("ethereum")

        val exception = assertThrows<ResponseStatusException> { service.transfer(command) }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("must be greater than the fee amount")
        assertThat(source.holding).isEqualByComparingTo("10")
        verify(exactly = 0) { holdingRepository.upsertHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should reject when the source fee-asset balance is insufficient without changing holdings`() {
        val source = holding(sourceHoldingId, "render-token", 5690L, "1.5", sourcePlatform)
        val feeHolding = holding(UUID.randomUUID(), "ethereum", 1027L, "0.005", sourcePlatform)
        val command = command(
            quantity = "1",
            fee = fee("0.01", "ethereum", 1027L),
        )
        stubHoldings(source, feeHolding)

        every { cryptoService.retrieveCryptoByIds("ethereum", 1027L) } returns cryptoResponse("ethereum")

        val exception = assertThrows<ResponseStatusException> { service.transfer(command) }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("Insufficient balance for crypto 'ethereum'")
        assertThat(source.holding).isEqualByComparingTo("1.5")
        assertThat(feeHolding.holding).isEqualByComparingTo("0.005")
        verify(exactly = 0) { holdingRepository.upsertHolding(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `should reject transfer to the source platform`() {
        val source = holding(sourceHoldingId, "ethereum", 1027L, "1", sourcePlatform)

        every {
            holdingRepository.findTransferSourceReferenceById(sourceHoldingId)
        } returns sourceReference(source)
        every { platformService.getPlatformEntityByIdOrThrow(sourcePlatformId) } returns sourcePlatform

        val exception = assertThrows<ResponseStatusException> {
            service.transfer(command(quantity = "1", targetId = sourcePlatformId, fee = null))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.BAD_REQUEST)
        assertThat(exception.reason).contains("must be different")
        verify(exactly = 0) { holdingRepository.findHoldingForUpdate(any(), any(), any()) }
    }

    private fun stubHoldings(vararg holdings: CryptoHoldingEntity) {
        val source = holdings.first { it.id == sourceHoldingId }
        val holdingByKey = holdings.associateBy(::key)

        every {
            holdingRepository.findTransferSourceReferenceById(sourceHoldingId)
        } returns sourceReference(source)
        every { platformService.getPlatformEntityByIdOrThrow(sourcePlatformId) } returns sourcePlatform
        every { platformService.getPlatformEntityByIdOrThrow(targetPlatformId) } returns targetPlatform
        every { platformService.getPlatformEntityForUpdateOrThrow(targetPlatformId) } returns targetPlatform
        every {
            holdingRepository.findHoldingForUpdate(any(), any(), any())
        } answers {
            val key = Triple(firstArg<String>(), secondArg<Long>(), thirdArg<UUID>())
            holdingByKey[key]
        }
    }

    private fun key(holding: CryptoHoldingEntity) = Triple(
        holding.coinGeckoId,
        holding.coinMarketCapId,
        holding.platform.id!!,
    )

    private fun sourceReference(holding: CryptoHoldingEntity) = object : TransferSourceReference {
        override val coinGeckoId = holding.coinGeckoId
        override val coinMarketCapId = holding.coinMarketCapId
        override val platformId = holding.platform.id!!
    }

    private fun holding(
        id: UUID,
        coingeckoId: String,
        coinMarketCapId: Long,
        quantity: String,
        platform: PlatformEntity,
    ) = CryptoHoldingEntity(
        id = id,
        coinGeckoId = coingeckoId,
        coinMarketCapId = coinMarketCapId,
        holding = BigDecimal(quantity),
        platform = platform,
    )

    private fun command(
        quantity: String,
        sendFullQuantity: Boolean = false,
        targetId: UUID = targetPlatformId,
        fee: TransferFeeCommand? = null,
    ) = TransferCryptoCommand(
        idempotencyKey = "transfer-test-key",
        holdingId = sourceHoldingId,
        targetPlatformId = targetId,
        quantityToTransfer = BigDecimal(quantity),
        sendFullQuantity = sendFullQuantity,
        fee = fee,
    )

    private fun fee(amount: String, coingeckoId: String, coinMarketCapId: Long) = TransferFeeCommand(
        amount = BigDecimal(amount),
        asset = CryptoReference(coingeckoId, coinMarketCapId),
    )

    private fun cryptoResponse(coingeckoId: String) = CryptoResponse(
        name = coingeckoId,
        coingeckoId = coingeckoId,
        symbol = coingeckoId.uppercase(),
        image = null,
        price = "1.00",
        priceChange = PriceChange(0.0, 0.0, 0.0, 0.0),
        isStablecoin = false,
    )
}
