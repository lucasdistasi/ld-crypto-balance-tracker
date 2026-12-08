package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.entity.CryptoGoalEntity
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import java.math.BigDecimal
import java.sql.SQLException
import java.util.UUID

@ActiveProfiles("postgres-test")
class CryptoGoalRepositoryPostgresIntegrationTest : AbstractIntegrationTest(), PostgresContainerSupport {

    @Autowired
    private lateinit var cryptoGoalRepository: CryptoGoalRepository

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @BeforeEach
    fun setUp() {
        cryptoGoalRepository.deleteAll()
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

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1"])
    fun `should reject a non-positive target quantity at the database level`(targetQuantity: String) {
        val exception = assertThrows<DataIntegrityViolationException> {
            jdbcTemplate.update(
                """
                    INSERT INTO crypto_goals (id, coingecko_id, coinmarketcap_id, target_quantity)
                    VALUES (?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                "bitcoin-$targetQuantity",
                1L,
                BigDecimal(targetQuantity),
            )
        }

        val sqlException = generateSequence(exception.cause) { it.cause }
            .filterIsInstance<SQLException>()
            .first()
        assertThat(sqlException.sqlState).isEqualTo("23514")
        assertThat(sqlException.message).contains("chk_crypto_goals_target_quantity_positive")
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
        assertThatCode { cryptoGoalRepository.deleteById(UUID.randomUUID()) }.doesNotThrowAnyException()
    }

    @Test
    fun `should return goals in CoinGecko ID order when paginating`() {
        cryptoGoalRepository.saveAll(
            listOf(
                goal("tether", 825L),
                goal("bitcoin", 1L),
                goal("ethereum", 1027L),
            )
        )

        val firstPage = cryptoGoalRepository.findAll(
            PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "coinGeckoId")),
        )
        val secondPage = cryptoGoalRepository.findAll(
            PageRequest.of(1, 2, Sort.by(Sort.Direction.ASC, "coinGeckoId")),
        )

        assertThat(firstPage.content.map { it.coinGeckoId }).containsExactly("bitcoin", "ethereum")
        assertThat(firstPage.totalElements).isEqualTo(3)
        assertThat(firstPage.totalPages).isEqualTo(2)
        assertThat(secondPage.content.map { it.coinGeckoId }).containsExactly("tether")
    }

    @Test
    fun `should detect a duplicate when either crypto identifier matches`() {
        cryptoGoalRepository.saveAndFlush(goal("bitcoin", 1L))

        assertThat(cryptoGoalRepository.existsByCoinGeckoIdOrCoinMarketCapId("bitcoin", 2L)).isTrue()
        assertThat(cryptoGoalRepository.existsByCoinGeckoIdOrCoinMarketCapId("ethereum", 1L)).isTrue()
        assertThat(cryptoGoalRepository.existsByCoinGeckoIdOrCoinMarketCapId("ethereum", 2L)).isFalse()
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
