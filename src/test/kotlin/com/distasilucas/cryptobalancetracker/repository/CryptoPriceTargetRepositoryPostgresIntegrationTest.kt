package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.entity.CryptoPriceTargetEntity
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatCode
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.ActiveProfiles
import java.math.BigDecimal
import java.sql.SQLException
import java.util.UUID

@ActiveProfiles("postgres-test")
class CryptoPriceTargetRepositoryPostgresIntegrationTest : AbstractIntegrationTest(), PostgresContainerSupport {

    @Autowired
    private lateinit var cryptoPriceTargetRepository: CryptoPriceTargetRepository

    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @BeforeEach
    fun setUp() {
        cryptoPriceTargetRepository.deleteAll()
    }

    @Test
    fun `should persist target prices with decimal precision`() {
        val targetPrice = BigDecimal("12345.123456789012345678")
        val saved = cryptoPriceTargetRepository.saveAndFlush(priceTarget("bitcoin", targetPrice))

        val loaded = cryptoPriceTargetRepository.findById(checkNotNull(saved.id))

        assertThat(loaded).isPresent
        assertThat(loaded.get().targetPrice).isEqualByComparingTo(targetPrice)
    }

    @ParameterizedTest
    @ValueSource(strings = ["0", "-1"])
    fun `should reject a non-positive target price at the database level`(targetPrice: String) {
        val exception = assertThrows<DataIntegrityViolationException> {
            jdbcTemplate.update(
                """
                    INSERT INTO crypto_price_targets (id, coingecko_id, coinmarketcap_id, target_price)
                    VALUES (?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                "bitcoin-$targetPrice",
                1L,
                BigDecimal(targetPrice),
            )
        }

        val sqlException = generateSequence(exception.cause) { it.cause }
            .filterIsInstance<SQLException>()
            .first()
        assertThat(sqlException.sqlState).isEqualTo("23514")
        assertThat(sqlException.message).contains("chk_crypto_price_targets_target_price_positive")
    }

    @Test
    fun `should count targets and find a matching target price by CoinGecko ID`() {
        cryptoPriceTargetRepository.saveAndFlush(priceTarget("bitcoin", BigDecimal("50000")))
        cryptoPriceTargetRepository.saveAndFlush(priceTarget("bitcoin", BigDecimal("100000")))
        cryptoPriceTargetRepository.saveAndFlush(priceTarget("ethereum", BigDecimal("5000")))

        assertThat(cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin")).isEqualTo(2L)
        assertThat(cryptoPriceTargetRepository.countByCoinGeckoId("solana")).isZero()
        assertThat(
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice(
                "bitcoin",
                BigDecimal("100000.00")
            )
        ).isTrue()
        assertThat(
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice(
                "bitcoin",
                BigDecimal("5000")
            )
        ).isFalse()
    }

    @Test
    fun `should allow more than five distinct targets for one crypto at the database level`() {
        val targets = (1..6).map { price ->
            priceTarget("bitcoin", BigDecimal(price * 10000))
        }

        cryptoPriceTargetRepository.saveAllAndFlush(targets)

        assertThat(cryptoPriceTargetRepository.countByCoinGeckoId("bitcoin")).isEqualTo(6L)
    }

    @Test
    fun `should return target pages sorted by crypto and target price`() {
        cryptoPriceTargetRepository.saveAllAndFlush(
            listOf(
                priceTarget("ethereum", BigDecimal("5000")),
                priceTarget("bitcoin", BigDecimal("100000")),
                priceTarget("bitcoin", BigDecimal("50000")),
            )
        )
        val pageable = PageRequest.of(
            0,
            2,
            Sort.by(Sort.Direction.ASC, "coinGeckoId", "targetPrice"),
        )

        val page = cryptoPriceTargetRepository.findAll(pageable)

        assertThat(page.totalElements).isEqualTo(3)
        assertThat(page.totalPages).isEqualTo(2)
        assertThat(page.hasNext()).isTrue()
        assertThat(page.content.map { it.coinGeckoId }).containsExactly("bitcoin", "bitcoin")
        assertThat(page.content[0].targetPrice).isEqualByComparingTo("50000")
        assertThat(page.content[1].targetPrice).isEqualByComparingTo("100000")
    }

    @Test
    fun `should enforce unique target prices for the same crypto`() {
        cryptoPriceTargetRepository.saveAndFlush(priceTarget("bitcoin", BigDecimal("100000.00")))

        assertThrows<DataIntegrityViolationException> {
            cryptoPriceTargetRepository.saveAndFlush(priceTarget("bitcoin", BigDecimal("100000")))
        }
    }

    @Test
    fun `should match equivalent target prices while excluding the target being updated`() {
        val current = cryptoPriceTargetRepository.saveAndFlush(priceTarget("bitcoin", BigDecimal("100000")))
        val other = cryptoPriceTargetRepository.saveAndFlush(priceTarget("bitcoin", BigDecimal("150000")))

        assertThat(
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot(
                "bitcoin",
                BigDecimal("100000.00"),
                checkNotNull(current.id),
            )
        ).isFalse()
        assertThat(
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot(
                "bitcoin",
                BigDecimal("150000.00"),
                checkNotNull(current.id),
            )
        ).isTrue()
        assertThat(other.id).isNotEqualTo(current.id)
    }

    @Test
    fun `should allow the same target price for different cryptos`() {
        cryptoPriceTargetRepository.saveAndFlush(priceTarget("bitcoin", BigDecimal("50000")))
        cryptoPriceTargetRepository.saveAndFlush(priceTarget("ethereum", BigDecimal("50000")))

        assertThat(cryptoPriceTargetRepository.count()).isEqualTo(2L)
    }

    @Test
    fun `should delete a target by ID and ignore an absent ID`() {
        val saved = cryptoPriceTargetRepository.saveAndFlush(priceTarget("bitcoin", BigDecimal("100000")))
        val targetId = checkNotNull(saved.id)

        cryptoPriceTargetRepository.deleteById(targetId)

        assertThat(cryptoPriceTargetRepository.existsById(targetId)).isFalse()
    }

    @Test
    fun `should not fail when deleting an absent goal ID`() {
        assertThatCode { cryptoPriceTargetRepository.deleteById(UUID.randomUUID()) }.doesNotThrowAnyException()
    }

    private fun priceTarget(
        coinGeckoId: String,
        targetPrice: BigDecimal,
    ) = CryptoPriceTargetEntity(
        coinGeckoId = coinGeckoId,
        coinMarketCapId = if (coinGeckoId == "bitcoin") 1L else 1027L,
        targetPrice = targetPrice,
    )
}
