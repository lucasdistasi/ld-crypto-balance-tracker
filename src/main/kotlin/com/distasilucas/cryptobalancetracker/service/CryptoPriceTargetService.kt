package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.CryptoPriceTargetEntity
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTarget
import com.distasilucas.cryptobalancetracker.model.CryptoPriceTargetCrypto
import com.distasilucas.cryptobalancetracker.model.command.CreateCryptoPriceTargetCommand
import com.distasilucas.cryptobalancetracker.repository.CryptoPriceTargetRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.math.RoundingMode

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

        validatePriceTargetDoesNotExists(command)

        val crypto = cryptoService.retrieveCryptoByIds(command.coinGeckoId, command.coinMarketCapId)
        cryptoService.saveCrypto(command.coinGeckoId, command.coinMarketCapId)

        val currentPriceUsd = crypto.price.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
        if (currentPriceUsd == null) {
            log.warn {
                "Invalid USD price '${crypto.price}' for coingeckoId=${command.coinGeckoId}; " +
                        "saving price target with unavailable valuation"
            }
        }

        val changeToTargetUsd = currentPriceUsd?.let { command.targetPrice.subtract(it) }
        val changeToTargetPercentage = currentPriceUsd?.let { currentPrice ->
            command.targetPrice
                .subtract(currentPrice)
                .multiply(BigDecimal("100"))
                .divide(currentPrice, 2, RoundingMode.HALF_UP)
                .toDouble()
        }

        val savedTarget = cryptoPriceTargetRepository.save(
            CryptoPriceTargetEntity(
                coinGeckoId = command.coinGeckoId,
                coinMarketCapId = command.coinMarketCapId,
                targetPrice = command.targetPrice,
            )
        )

        return CryptoPriceTarget(
            id = savedTarget.id,
            crypto = CryptoPriceTargetCrypto(
                coinGeckoId = crypto.coingeckoId,
                coinMarketCapId = savedTarget.coinMarketCapId,
                name = crypto.name,
                symbol = crypto.symbol,
                image = crypto.image,
            ),
            targetPrice = savedTarget.targetPrice,
            currentPriceUsd = currentPriceUsd,
            changeToTargetUsd = changeToTargetUsd,
            changeToTargetPercentage = changeToTargetPercentage,
            usdPriceAvailable = currentPriceUsd != null,
        )
    }

    private fun validatePriceTargetDoesNotExists(command: CreateCryptoPriceTargetCommand) {
        if (cryptoPriceTargetRepository.existsByCoinGeckoIdAndTargetPrice(command.coinGeckoId, command.targetPrice)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "A price target already exists for crypto '${command.coinGeckoId}' at the requested price",
            )
        }
    }
}
