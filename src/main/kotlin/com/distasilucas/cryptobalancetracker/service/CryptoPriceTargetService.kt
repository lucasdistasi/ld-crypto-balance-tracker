package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoPriceTargetEntity
import com.distasilucas.cryptobalancetracker.mapper.toResponse
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTarget
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTargetCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.command.UpdateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.response.PageCryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.repository.CryptoPriceTargetRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.domain.Pageable
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID

private const val MAX_PRICE_TARGETS_PER_CRYPTO = 5

@Service
class CryptoPriceTargetService(
    private val cryptoPriceTargetRepository: CryptoPriceTargetRepository,
    private val cryptoService: CryptoService,
) {

    private val log = KotlinLogging.logger("CryptoPriceTargetService")

    fun savePriceTarget(command: CreateCryptoPriceTargetCommand): CryptoPriceTarget {
        val existingTargetCount = cryptoPriceTargetRepository.countByCoinGeckoId(command.coinGeckoId)

        if (existingTargetCount >= MAX_PRICE_TARGETS_PER_CRYPTO) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Crypto with CoinGecko ID '${command.coinGeckoId}' already has the maximum of $MAX_PRICE_TARGETS_PER_CRYPTO price targets",
            )
        }

        validatePriceTargetDoesNotExist(command.coinGeckoId, command.targetPrice)

        val crypto = cryptoService.retrieveCryptoByIds(command.coinGeckoId, command.coinMarketCapId)
        cryptoService.saveCrypto(command.coinGeckoId, command.coinMarketCapId)

        val response = buildPriceTarget(
            coinGeckoId = command.coinGeckoId,
            coinMarketCapId = command.coinMarketCapId,
            targetPrice = command.targetPrice,
            crypto = crypto,
        )

        val savedTarget = cryptoPriceTargetRepository.save(
            CryptoPriceTargetEntity(
                coinGeckoId = command.coinGeckoId,
                coinMarketCapId = command.coinMarketCapId,
                targetPrice = command.targetPrice,
            )
        )

        return response.copy(id = savedTarget.id)
    }

    fun getPriceTargetById(id: UUID): CryptoPriceTarget {
        val target = cryptoPriceTargetRepository.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Crypto price target with id $id not found")
        }

        val crypto = cryptoService.retrieveCryptoByIds(target.coinGeckoId, target.coinMarketCapId)
        return buildPriceTarget(
            id = target.id,
            coinGeckoId = target.coinGeckoId,
            coinMarketCapId = target.coinMarketCapId,
            targetPrice = target.targetPrice,
            crypto = crypto,
        )
    }

    fun getPriceTargets(pageable: Pageable): PageCryptoPriceTargetResponse {
        val targetsPage = cryptoPriceTargetRepository.findAll(pageable)
        val targets = targetsPage.content.toList()
        val content = if (targets.isEmpty()) {
            emptyList()
        } else {
            val coinGeckoIds = targets.map(CryptoPriceTargetEntity::coinGeckoId).toSet()
            val cryptosById = cryptoService.retrieveAllByIds(coinGeckoIds)
                .associateBy(CryptoResponse::coingeckoId)

            val missingCryptoIds = coinGeckoIds - cryptosById.keys
            if (missingCryptoIds.isNotEmpty()) {
                throwCryptoMetadataUnavailable(missingCryptoIds)
            }

            targets.map { target ->
                val crypto = checkNotNull(cryptosById[target.coinGeckoId])
                buildPriceTarget(
                    id = target.id,
                    coinGeckoId = target.coinGeckoId,
                    coinMarketCapId = target.coinMarketCapId,
                    targetPrice = target.targetPrice,
                    crypto = crypto,
                ).toResponse()
            }
        }

        return PageCryptoPriceTargetResponse(
            page = targetsPage.number,
            totalPages = targetsPage.totalPages,
            totalElements = targetsPage.totalElements,
            currentPageSize = targetsPage.numberOfElements,
            hasNextPage = targetsPage.hasNext(),
            hasPreviousPage = targetsPage.hasPrevious(),
            content = content,
        )
    }

    fun updatePriceTarget(id: UUID, command: UpdateCryptoPriceTargetCommand): CryptoPriceTarget {
        val target = cryptoPriceTargetRepository.findById(id).orElseThrow {
            ResponseStatusException(HttpStatus.NOT_FOUND, "Crypto price target with id $id not found")
        }

        validatePriceTargetDoesNotExist(target.coinGeckoId, command.targetPrice, excludingId = id)

        // Resolve response data before changing the entity so downstream failures
        // cannot leave the target updated while the request reports an error.
        val crypto = cryptoService.retrieveCryptoByIds(target.coinGeckoId, target.coinMarketCapId)
        val response = buildPriceTarget(
            id = target.id,
            coinGeckoId = target.coinGeckoId,
            coinMarketCapId = target.coinMarketCapId,
            targetPrice = command.targetPrice,
            crypto = crypto,
        )

        target.targetPrice = command.targetPrice
        cryptoPriceTargetRepository.save(target)

        return response
    }

    fun deletePriceTarget(id: UUID) {
        log.debug { "Deleting crypto price target with id $id if it exists" }
        cryptoPriceTargetRepository.deleteById(id)
    }

    private fun buildPriceTarget(
        id: UUID? = null,
        coinGeckoId: String,
        coinMarketCapId: Long,
        targetPrice: BigDecimal,
        crypto: CryptoResponse,
    ): CryptoPriceTarget {
        val currentPriceUsd = crypto.price.usd.takeIf { it > BigDecimal.ZERO }
        val currentPriceBtc = crypto.price.btc
        if (currentPriceUsd == null) {
            log.warn {
                "USD price '${crypto.price.usd}' is not positive for coingeckoId=$coinGeckoId; " +
                        "returning price target with unavailable valuation"
            }
        }

        val changeToTargetUsd = currentPriceUsd?.let { targetPrice.subtract(it) }
        val changeToTargetPercentage = currentPriceUsd?.let { currentPrice ->
            targetPrice
                .subtract(currentPrice)
                .multiply(BigDecimal("100"))
                .divide(currentPrice, 2, RoundingMode.HALF_UP)
                .toDouble()
        }

        return CryptoPriceTarget(
            id = id,
            crypto = CryptoPriceTargetCrypto(
                coinGeckoId = crypto.coingeckoId,
                coinMarketCapId = coinMarketCapId,
                name = crypto.name,
                symbol = crypto.symbol,
                image = crypto.image,
            ),
            targetPrice = targetPrice,
            currentPriceUsd = currentPriceUsd,
            currentPriceBtc = currentPriceBtc,
            changeToTargetUsd = changeToTargetUsd,
            changeToTargetPercentage = changeToTargetPercentage,
            usdPriceAvailable = currentPriceUsd != null,
        )
    }

    private fun validatePriceTargetDoesNotExist(
        coinGeckoId: String,
        targetPrice: BigDecimal,
        excludingId: UUID? = null,
    ) {
        val targetExists = if (excludingId == null) {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice(coinGeckoId, targetPrice)
        } else {
            cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPriceAndIdNot(coinGeckoId, targetPrice, excludingId)
        }

        if (targetExists) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "A price target already exists for crypto '$coinGeckoId' at the requested price",
            )
        }
    }

    private fun throwCryptoMetadataUnavailable(coinGeckoIds: Set<String>): Nothing {
        coinGeckoIds.forEach { coinGeckoId ->
            log.warn {
                "Crypto with coingeckoId=$coinGeckoId was not found in ld-crypto-service; " +
                    "cannot return the crypto price target response"
            }
        }
        throw ResponseStatusException(
            HttpStatus.BAD_GATEWAY,
            "Crypto metadata unavailable for price target crypto IDs: ${coinGeckoIds.sorted().joinToString()}",
        )
    }
}
