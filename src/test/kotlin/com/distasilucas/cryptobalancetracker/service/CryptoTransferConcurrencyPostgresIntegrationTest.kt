package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.command.TransferCryptoCommand
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoTransactionIdempotencyRepository
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.test.context.ActiveProfiles
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@ActiveProfiles("postgres-test")
class CryptoTransferConcurrencyPostgresIntegrationTest : AbstractIntegrationTest(), PostgresContainerSupport {

    @Autowired
    private lateinit var cryptoTransferService: CryptoTransferService

    @Autowired
    private lateinit var cryptoHoldingRepository: CryptoHoldingRepository

    @Autowired
    private lateinit var idempotencyRepository: CryptoTransactionIdempotencyRepository

    @Autowired
    private lateinit var platformRepository: PlatformRepository

    @MockkBean
    private lateinit var platformServiceMock: PlatformService

    private lateinit var sourcePlatform: PlatformEntity
    private lateinit var firstTargetPlatform: PlatformEntity
    private lateinit var secondTargetPlatform: PlatformEntity
    private lateinit var sourceHoldingId: UUID
    private lateinit var bothRequestsReadSource: CountDownLatch

    @BeforeEach
    fun setUp() {
        cryptoHoldingRepository.deleteAll()
        idempotencyRepository.deleteAll()
        platformRepository.deleteAll()

        sourcePlatform = platformRepository.save(PlatformEntity("SOURCE-${UUID.randomUUID()}", "COLD_WALLET"))
        firstTargetPlatform = platformRepository.save(PlatformEntity("TARGET-A-${UUID.randomUUID()}", "CEX"))
        secondTargetPlatform = platformRepository.save(PlatformEntity("TARGET-B-${UUID.randomUUID()}", "CEX"))
        cryptoHoldingRepository.upsertHolding(
            UUID.randomUUID(),
            "render-token",
            5690L,
            BigDecimal("100"),
            sourcePlatform.id!!,
        )
        sourceHoldingId = cryptoHoldingRepository
            .findByCoinGeckoIdAndCoinMarketCapIdAndPlatform("render-token", 5690L, sourcePlatform)!!
            .id!!
        bothRequestsReadSource = CountDownLatch(2)

        every {
            platformServiceMock.getPlatformEntityByIdOrThrow(sourcePlatform.id!!)
        } answers {
            bothRequestsReadSource.countDown()
            check(bothRequestsReadSource.await(10, TimeUnit.SECONDS)) {
                "Both transfer requests must read the source holding before either proceeds"
            }
            sourcePlatform
        }
        every {
            platformServiceMock.getPlatformEntityByIdOrThrow(firstTargetPlatform.id!!)
        } returns firstTargetPlatform
        every {
            platformServiceMock.getPlatformEntityByIdOrThrow(secondTargetPlatform.id!!)
        } returns secondTargetPlatform
        every {
            platformServiceMock.getPlatformEntityForUpdateOrThrow(firstTargetPlatform.id!!)
        } returns firstTargetPlatform
        every {
            platformServiceMock.getPlatformEntityForUpdateOrThrow(secondTargetPlatform.id!!)
        } returns secondTargetPlatform
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    fun `should reject one concurrent transfer when both would overspend the same source holding`() {
        val commands = listOf(
            transferCommand(firstTargetPlatform.id!!, "concurrent-transfer-a"),
            transferCommand(secondTargetPlatform.id!!, "concurrent-transfer-b"),
        )
        val start = CountDownLatch(1)
        val finished = CountDownLatch(commands.size)
        val executor = Executors.newFixedThreadPool(commands.size)

        val outcomes = commands.map { command ->
            executor.submit<TransferOutcome> {
                try {
                    start.await()
                    cryptoTransferService.transfer(command)
                    TransferOutcome.SUCCESS
                } catch (exception: ResponseStatusException) {
                    if (exception.statusCode == HttpStatus.BAD_REQUEST) {
                        TransferOutcome.INSUFFICIENT_BALANCE
                    } else {
                        throw exception
                    }
                } finally {
                    finished.countDown()
                }
            }
        }

        start.countDown()
        assertThat(finished.await(30, TimeUnit.SECONDS)).isTrue()
        executor.shutdown()
        assertThat(executor.awaitTermination(30, TimeUnit.SECONDS)).isTrue()

        assertThat(outcomes.map { it.get() })
            .containsExactlyInAnyOrder(TransferOutcome.SUCCESS, TransferOutcome.INSUFFICIENT_BALANCE)

        val source = cryptoHoldingRepository.findById(sourceHoldingId).orElseThrow()
        val destinationHoldings = listOf(firstTargetPlatform, secondTargetPlatform).mapNotNull { platform ->
            cryptoHoldingRepository.findByCoinGeckoIdAndCoinMarketCapIdAndPlatform(
                "render-token",
                5690L,
                platform,
            )
        }

        assertThat(source.holding).isEqualByComparingTo("20")
        assertThat(destinationHoldings.map { it.holding }.fold(BigDecimal.ZERO, BigDecimal::add))
            .isEqualByComparingTo("80")
        assertThat(
            source.holding.add(destinationHoldings.map { it.holding }.fold(BigDecimal.ZERO, BigDecimal::add))
        ).isEqualByComparingTo("100")
    }

    private fun transferCommand(targetPlatformId: UUID, idempotencyKey: String) = TransferCryptoCommand(
        idempotencyKey = idempotencyKey,
        holdingId = sourceHoldingId,
        targetPlatformId = targetPlatformId,
        quantityToTransfer = BigDecimal("80"),
        sendFullQuantity = false,
        fee = null,
    )

    private enum class TransferOutcome {
        SUCCESS,
        INSUFFICIENT_BALANCE,
    }
}
