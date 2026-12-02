package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.DateBalanceRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate
import java.util.UUID

@Service
class DateBalanceService(
    private val clock: Clock,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
    private val cryptoService: CryptoService,
    private val dateBalanceRepository: DateBalanceRepository,
) {

    private val log = KotlinLogging.logger("DateBalanceService")

    fun upsertTodayBalance() {
        val today = LocalDate.now(clock)
        val holdings = cryptoHoldingRepository.findAll()
        val usdBalance = calculateUsdBalance(holdings)

        dateBalanceRepository.upsert(UUID.randomUUID(), today, usdBalance)
        log.debug { "Upserted daily USD balance for $today: $usdBalance" }
    }

    private fun calculateUsdBalance(holdings: List<CryptoHoldingEntity>): BigDecimal {
        if (holdings.isEmpty()) {
            return BigDecimal.ZERO
        }

        val coinGeckoIds = holdings.mapTo(mutableSetOf()) { it.coinGeckoId }
        val cryptosById = cryptoService.retrieveAllByIds(coinGeckoIds).associateBy { it.coingeckoId }
        val missingCryptoIds = coinGeckoIds - cryptosById.keys

        if (missingCryptoIds.isNotEmpty()) {
            throw IllegalStateException("Unable to calculate daily USD balance: prices missing for $missingCryptoIds")
        }

        return holdings.fold(BigDecimal.ZERO) { total, holding ->
            val price = cryptosById.getValue(holding.coinGeckoId).price.toBigDecimalOrNull()
                ?: throw IllegalStateException(
                    "Unable to calculate daily USD balance: invalid USD price for ${holding.coinGeckoId}",
                )

            total + holding.holding.multiply(price)
        }
    }
}
