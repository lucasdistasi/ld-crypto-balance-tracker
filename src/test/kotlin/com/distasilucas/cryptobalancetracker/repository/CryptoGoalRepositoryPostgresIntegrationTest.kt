package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.entity.CryptoGoalEntity
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.test.context.ActiveProfiles
import java.math.BigDecimal
import java.util.UUID

@ActiveProfiles("postgres-test")
class CryptoGoalRepositoryPostgresIntegrationTest : AbstractIntegrationTest(), PostgresContainerSupport {

    @Autowired
    private lateinit var cryptoGoalRepository: CryptoGoalRepository

    @Autowired
    private lateinit var cryptoHoldingRepository: CryptoHoldingRepository

    @Autowired
    private lateinit var platformRepository: PlatformRepository

    @BeforeEach
    fun setUp() {
        cryptoGoalRepository.deleteAll()
        cryptoHoldingRepository.deleteAll()
        platformRepository.deleteAll()
    }

    @Test
    fun `should persist target quantities with decimal precision`() {
        val targetQuantity = BigDecimal("0.123456789012345678")
        val saved = cryptoGoalRepository.saveAndFlush(goal("bitcoin", 1L, targetQuantity))

        val goalEntity = cryptoGoalRepository.findById(checkNotNull(saved.id))

        assertTrue(goalEntity.isPresent)
        assertThat(goalEntity.get().targetQuantity)
            .isEqualByComparingTo(targetQuantity)
    }

    @Test
    fun `should enforce unique CoinGecko IDs`() {
        cryptoGoalRepository.saveAndFlush(goal("bitcoin", 1L))

        assertThrows<DataIntegrityViolationException> {
            cryptoGoalRepository.saveAndFlush(goal("bitcoin", 2L))
        }
    }

    @Test
    fun `should enforce unique CoinMarketCap IDs`() {
        cryptoGoalRepository.saveAndFlush(goal("bitcoin", 1L))

        assertThrows<DataIntegrityViolationException> {
            cryptoGoalRepository.saveAndFlush(goal("ethereum", 1L))
        }
    }

    @Test
    fun `should delete an existing goal by ID`() {
        val saved = cryptoGoalRepository.saveAndFlush(goal("bitcoin", 1L))
        val goalId = checkNotNull(saved.id)

        cryptoGoalRepository.deleteById(goalId)
        cryptoGoalRepository.flush()

        assertThat(cryptoGoalRepository.findById(goalId)).isEmpty
    }

    @Test
    fun `should not fail when deleting an absent goal ID`() {
        assertThatCode { cryptoGoalRepository.deleteById(UUID.randomUUID()) }
            .doesNotThrowAnyException()
    }

    @Test
    fun `should detect a duplicate when either crypto identifier matches`() {
        cryptoGoalRepository.saveAndFlush(goal("bitcoin", 1L))

        assertThat(cryptoGoalRepository.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 2L)).isTrue()
        assertThat(cryptoGoalRepository.existsByCoinGeckoIdOrCoinMarketCapId("ethereum", 1L)).isTrue()
        assertThat(cryptoGoalRepository.existsByCoinGeckoIdOrCoinMarketCapId("ethereum", 2L)).isFalse()
    }

    @Test
    fun `should sum positive holdings across platforms and return zero without holdings`() {
        val firstPlatform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))
        val secondPlatform = platformRepository.save(PlatformEntity("LEDGER", "COLD_WALLET"))
        cryptoHoldingRepository.saveAll(
            listOf(
                CryptoHoldingEntity(
                    coinGeckoId = "bitcoin",
                    coinMarketCapId = 1L,
                    holding = BigDecimal("0.25"),
                    platform = firstPlatform,
                ),
                CryptoHoldingEntity(
                    coinGeckoId = "bitcoin",
                    coinMarketCapId = 1L,
                    holding = BigDecimal("0.75"),
                    platform = secondPlatform,
                ),
            )
        )

        assertThat(cryptoHoldingRepository.sumPositiveHoldingsByCoinGeckoId("bitcoin"))
            .isEqualByComparingTo("1.00")
        assertThat(cryptoHoldingRepository.sumPositiveHoldingsByCoinGeckoId("ethereum"))
            .isEqualByComparingTo(BigDecimal.ZERO)
    }

    private fun goal(
        coinGeckoId: String,
        coinMarketCapId: Long,
        targetQuantity: BigDecimal = BigDecimal.ONE,
    ) = CryptoGoalEntity(
        coinGeckoId = coinGeckoId,
        coinMarketCapId = coinMarketCapId,
        targetQuantity = targetQuantity,
    )
}
