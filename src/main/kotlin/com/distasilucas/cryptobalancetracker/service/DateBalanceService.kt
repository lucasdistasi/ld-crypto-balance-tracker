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
        val holdings = cryptoHoldingRepository.findAll().toList()
        val balance = calculateUsdBalance(holdings)

        dateBalanceRepository.upsert(UUID.randomUUID(), today, balance)
        log.debug { "Upserted daily balance for $today: $balance" }
    }

    private fun calculateUsdBalance(holdings: List<CryptoHoldingEntity>): BigDecimal {
        if (holdings.isEmpty()) {
            return BigDecimal.ZERO
        }

        val coinGeckoIds = holdings.map { it.coinGeckoId }.toSet()
        val cryptosById = cryptoService.retrieveAllByIds(coinGeckoIds).associateBy { it.coingeckoId }
        val missingCryptoIds = coinGeckoIds - cryptosById.keys

        if (missingCryptoIds.isNotEmpty()) {
            log.warn {
                "Unable to calculate complete daily USD balance: prices missing for $missingCryptoIds; " +
                    "omitting those holdings from the saved balance"
            }
        }

        return holdings.fold(BigDecimal.ZERO) { total, holding ->
            val crypto = cryptosById[holding.coinGeckoId] ?: return@fold total
            val price = crypto.price.toBigDecimalOrNull()
                ?: throw IllegalStateException(
                    "Unable to calculate daily balance: invalid price for ${holding.coinGeckoId}",
                )

            total + holding.holding.multiply(price)
        }
    }
}
