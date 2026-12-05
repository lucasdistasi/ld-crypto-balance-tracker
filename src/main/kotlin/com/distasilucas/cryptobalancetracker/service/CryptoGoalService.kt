package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoGoalEntity
import com.distasilucas.cryptobalancetracker.model.CryptoGoal
import com.distasilucas.cryptobalancetracker.model.CryptoGoalCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.repository.CryptoGoalRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.math.RoundingMode

private val MAX_INCOMPLETE_COMPLETION_PERCENTAGE = BigDecimal("99.99")

@Service
class CryptoGoalService(
    private val cryptoGoalRepository: CryptoGoalRepository,
    private val cryptoHoldingRepository: CryptoHoldingRepository,
    private val cryptoService: CryptoService,
) {

    private val log = KotlinLogging.logger("CryptoGoalService")

    fun saveGoal(command: CreateCryptoGoalCommand): CryptoGoal {
        if (isGoalAlreadyPresent(command)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "A goal already exists for one of the provided crypto identifiers",
            )
        }

        // TODO - perhaps, retrieveCryptoByIds should save if not exists so we avoid calling cryptoService.saveCrypto
        // Then we create a scheduler to delete orphan cryptos
        val crypto = cryptoService.retrieveCryptoByIds(command.coinGeckoId, command.coinMarketCapId)
        cryptoService.saveCrypto(command.coinGeckoId, command.coinMarketCapId)

        val currentQuantity = cryptoHoldingRepository.sumPositiveHoldingsByCoinGeckoId(command.coinGeckoId)
        val remainingQuantity = command.targetQuantity.subtract(currentQuantity).max(BigDecimal.ZERO)
        val usdPrice = crypto.price.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }

        if (usdPrice == null) {
            log.warn {
                "Invalid USD price '${crypto.price}' for coingeckoId=${command.coinGeckoId}; " +
                    "saving goal without remaining USD value"
            }
        }

        val persistedGoal = cryptoGoalRepository.save(
            CryptoGoalEntity(
                coinGeckoId = command.coinGeckoId,
                coinMarketCapId = command.coinMarketCapId,
                targetQuantity = command.targetQuantity,
            )
        )

        val remainingValueUsd = when {
            remainingQuantity.compareTo(BigDecimal.ZERO) == 0 -> BigDecimal.ZERO
            usdPrice == null -> null
            else -> usdPrice.multiply(remainingQuantity)
        }

        return CryptoGoal(
            id = persistedGoal.id,
            crypto = CryptoGoalCrypto(
                coinGeckoId = crypto.coingeckoId,
                coinMarketCapId = command.coinMarketCapId,
                name = crypto.name,
                symbol = crypto.symbol,
                image = crypto.image,
            ),
            targetQuantity = command.targetQuantity,
            currentQuantity = currentQuantity,
            completionPercentage = calculateCompletionPercentage(currentQuantity, command.targetQuantity),
            remainingQuantity = remainingQuantity,
            remainingValueUsd = remainingValueUsd,
            usdPriceAvailable = usdPrice != null,
        )
    }

    private fun isGoalAlreadyPresent(command: CreateCryptoGoalCommand): Boolean =
        cryptoGoalRepository.existsByCoinGeckoIdOrCoinMarketCapId(command.coinGeckoId, command.coinMarketCapId)

    private fun calculateCompletionPercentage(currentQuantity: BigDecimal, targetQuantity: BigDecimal): Double {
        if (currentQuantity >= targetQuantity) return 100.0

        val roundedPercentage = currentQuantity
            .multiply(BigDecimal("100"))
            .divide(targetQuantity, 2, RoundingMode.HALF_UP)
        return roundedPercentage.min(MAX_INCOMPLETE_COMPLETION_PERCENTAGE).toDouble()
    }
}
