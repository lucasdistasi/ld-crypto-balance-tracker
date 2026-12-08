package com.distasilucas.cryptobalancetracker.repository

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.PostgresContainerSupport
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.ActiveProfiles
import java.math.BigDecimal

@ActiveProfiles("postgres-test")
class CryptoHoldingRepositoryPostgresIntegrationTest : AbstractIntegrationTest(), PostgresContainerSupport {

    @Autowired
    private lateinit var cryptoHoldingRepository: CryptoHoldingRepository

    @Autowired
    private lateinit var platformRepository: PlatformRepository

    @BeforeEach
    fun setUp() {
        cryptoHoldingRepository.deleteAll()
        platformRepository.deleteAll()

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
    }

    @Test
    fun `should sum positive holdings across platforms and return zero without positive holdings`() {
        assertThat(cryptoHoldingRepository.sumPositiveHoldingsByCoinGeckoId("bitcoin"))
            .isEqualByComparingTo("1.00")
        assertThat(cryptoHoldingRepository.sumPositiveHoldingsByCoinGeckoId("ethereum"))
            .isEqualByComparingTo(BigDecimal.ZERO)
    }

    @Test
    fun `should sum positive holdings for requested IDs and omit IDs without positive holdings`() {
        val quantitiesById = cryptoHoldingRepository.sumPositiveHoldingsByCoinGeckoIds(setOf("bitcoin", "ethereum"))

        assertThat(quantitiesById).hasSize(1)
        assertThat(quantitiesById.single().coinGeckoId).isEqualTo("bitcoin")
        assertThat(quantitiesById.single().quantity).isEqualByComparingTo("1.00")
    }
}
