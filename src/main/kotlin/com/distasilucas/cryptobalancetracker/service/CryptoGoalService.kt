package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoGoalEntity
import com.distasilucas.cryptobalancetracker.mapper.toResponse
import com.distasilucas.cryptobalancetracker.model.CryptoGoal
import com.distasilucas.cryptobalancetracker.model.CryptoGoalCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoGoalCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.PageCryptoGoalResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoGoalRepository
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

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
        val response = buildGoalResponse(
            crypto = crypto,
            coinMarketCapId = command.coinMarketCapId,
            targetQuantity = command.targetQuantity,
            currentQuantity = currentQuantity,
        )

        val persistedGoal = cryptoGoalRepository.save(
            CryptoGoalEntity(
                coinGeckoId = command.coinGeckoId,
                coinMarketCapId = command.coinMarketCapId,
                targetQuantity = command.targetQuantity,
            )
        )

        return response.copy(id = persistedGoal.id)
    }

    fun updateGoal(id: UUID, command: UpdateCryptoGoalCommand): CryptoGoal {
        val goal = cryptoGoalRepository.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Crypto goal with id $id not found")
        }

        // Resolve all downstream data before changing the goal so a failed lookup
        // cannot leave the target updated while the request reports an error.
        val crypto = cryptoService.retrieveCryptoByIds(goal.coinGeckoId, goal.coinMarketCapId)
        val currentQuantity = cryptoHoldingRepository.sumPositiveHoldingsByCoinGeckoId(goal.coinGeckoId)
        val response = buildGoalResponse(
            id = goal.id,
            crypto = crypto,
            coinMarketCapId = goal.coinMarketCapId,
            targetQuantity = command.targetQuantity,
            currentQuantity = currentQuantity,
        )

        goal.targetQuantity = command.targetQuantity
        val persistedGoal = cryptoGoalRepository.save(goal)

        return response.copy(id = persistedGoal.id)
    }

    fun deleteGoal(id: UUID) {
        log.debug { "Deleting crypto goal with id $id if it exists" }
        cryptoGoalRepository.deleteById(id)
    }

    fun getGoalById(id: UUID): CryptoGoal {
        val goal = cryptoGoalRepository.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Crypto goal with id $id not found")
        }

        val crypto = cryptoService.retrieveAllByIds(setOf(goal.coinGeckoId))
            .firstOrNull { it.coingeckoId == goal.coinGeckoId }
            ?: throwCryptoMetadataUnavailable(setOf(goal.coinGeckoId))
        val currentQuantity = cryptoHoldingRepository.sumPositiveHoldingsByCoinGeckoId(goal.coinGeckoId)

        return buildGoalResponse(
            id = goal.id,
            crypto = crypto,
            coinMarketCapId = goal.coinMarketCapId,
            targetQuantity = goal.targetQuantity,
            currentQuantity = currentQuantity,
        )
    }

    fun getGoals(pageable: Pageable): PageCryptoGoalResponse {
        val goalsPage = cryptoGoalRepository.findAll(pageable)
        val goals = goalsPage.content.toList()
        val content = if (goals.isEmpty()) {
            emptyList()
        } else {
            val coinGeckoIds = goals.map { it.coinGeckoId }.toSet()
            val cryptosById = cryptoService.retrieveAllByIds(coinGeckoIds)
                .associateBy(CryptoResponse::coingeckoId)

            val missingCryptoIds = coinGeckoIds - cryptosById.keys
            if (missingCryptoIds.isNotEmpty()) {
                throwCryptoMetadataUnavailable(missingCryptoIds)
            }

            val quantitiesById = cryptoHoldingRepository.sumPositiveHoldingsByCoinGeckoIds(coinGeckoIds)
                .associate { it.coinGeckoId to it.quantity }

            goals.map { goal ->
                val crypto = checkNotNull(cryptosById[goal.coinGeckoId])
                buildGoalResponse(
                    id = goal.id,
                    crypto = crypto,
                    coinMarketCapId = goal.coinMarketCapId,
                    targetQuantity = goal.targetQuantity,
                    currentQuantity = quantitiesById[goal.coinGeckoId] ?: BigDecimal.ZERO,
                ).toResponse()
            }
        }

        return PageCryptoGoalResponse(
            page = goalsPage.number,
            totalPages = goalsPage.totalPages,
            totalElements = goalsPage.totalElements,
            currentPageSize = goalsPage.numberOfElements,
            hasNextPage = goalsPage.hasNext(),
            hasPreviousPage = goalsPage.hasPrevious(),
            content = content,
        )
    }

    private fun throwCryptoMetadataUnavailable(coinGeckoIds: Set<String>): Nothing {
        coinGeckoIds.forEach { coinGeckoId ->
            log.warn {
                "Crypto with coingeckoId=$coinGeckoId was not found in ld-crypto-service; " +
                    "cannot return the crypto goal response"
            }
        }
        throw ResponseStatusException(
            HttpStatus.BAD_GATEWAY,
            "Crypto metadata unavailable for goal crypto IDs: ${coinGeckoIds.sorted().joinToString()}",
        )
    }

    private fun buildGoalResponse(
        id: UUID? = null,
        crypto: CryptoResponse,
        coinMarketCapId: Long,
        targetQuantity: BigDecimal,
        currentQuantity: BigDecimal,
    ): CryptoGoal {
        val remainingQuantity = targetQuantity.subtract(currentQuantity).max(BigDecimal.ZERO)
        val usdPrice = crypto.price.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }

        if (usdPrice == null) {
            log.warn {
                "Invalid USD price '${crypto.price}' for coingeckoId=${crypto.coingeckoId}; " +
                    "returning remaining USD value as unavailable"
            }
        }

        val remainingValueUsd = when {
            remainingQuantity.compareTo(BigDecimal.ZERO) == 0 -> BigDecimal.ZERO
            usdPrice == null -> null
            else -> usdPrice.multiply(remainingQuantity)
        }

        return CryptoGoal(
            id = id,
            crypto = CryptoGoalCrypto(
                coinGeckoId = crypto.coingeckoId,
                coinMarketCapId = coinMarketCapId,
                name = crypto.name,
                symbol = crypto.symbol,
                image = crypto.image,
            ),
            targetQuantity = targetQuantity,
            currentQuantity = currentQuantity,
            completionPercentage = calculateCompletionPercentage(currentQuantity, targetQuantity),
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
