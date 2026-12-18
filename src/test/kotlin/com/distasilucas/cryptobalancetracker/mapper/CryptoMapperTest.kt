package com.distasilucas.cryptobalancetracker.mapper

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.TransactionType
import com.distasilucas.cryptobalancetracker.model.command.CryptoReference
import com.distasilucas.cryptobalancetracker.model.command.FeeCommand
import com.distasilucas.cryptobalancetracker.model.command.RecordCryptoTransactionCommand
import com.distasilucas.cryptobalancetracker.model.external.crypto.CryptoResponse
import com.distasilucas.cryptobalancetracker.model.external.crypto.Price
import com.distasilucas.cryptobalancetracker.model.external.crypto.PriceChange
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoFee
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoInfo
import com.distasilucas.cryptobalancetracker.model.external.kafka.CryptoTransaction
import com.distasilucas.cryptobalancetracker.model.request.AssetRequest
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransactionRequest
import com.distasilucas.cryptobalancetracker.model.request.FeeRequest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.*

class CryptoMapperTest {

    private val coinGeckoId = "bitcoin"
    private val coinMarketCapId = 1L
    private val baseQuantity = BigDecimal("0.5")
    private val quoteAmount = BigDecimal("25000")
    private val unitPrice = BigDecimal("50000")
    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
    private val occurredAt = LocalDateTime.of(2025, 6, 15, 10, 30)
    private val transactionType = TransactionType.BUY

    private val platformEntity = PlatformEntity(platformId, "BINANCE", "CEX")

    private val cryptoResponse = CryptoResponse(
        name = "Bitcoin",
        coingeckoId = "bitcoin",
        symbol = "BTC",
        image = "https://example.com/bitcoin.png",
        price = Price(usd = BigDecimal("50000"), btc = null),
        priceChange = PriceChange(
            changePercentageIn1h = 0.5,
            changePercentageIn24h = 1.2,
            changePercentageIn7d = -0.3,
            changePercentageIn30d = 5.0,
        ),
        stablecoin = false,
    )

    private val baseCommand = RecordCryptoTransactionCommand(
        idempotencyKey = "mapper-test-key",
        crypto = CryptoReference(coinGeckoId, coinMarketCapId),
        stablecoin = CryptoReference("tether", 825L),
        baseQuantity = baseQuantity,
        quoteAmount = quoteAmount,
        unitPrice = unitPrice,
        platformId = platformId,
        occurredAt = occurredAt,
        side = transactionType,
        fee = null,
    )

    private val transactionRequest = CryptoTransactionRequest(
        platformId = platformId,
        side = transactionType,
        occurredAt = occurredAt,
        baseAsset = AssetRequest(coinGeckoId, coinMarketCapId),
        quoteAsset = AssetRequest("tether", 825L),
        baseQuantity = baseQuantity,
        quoteAmount = quoteAmount,
        unitPrice = unitPrice,
    )

    @Test
    fun `should map command to crypto transaction without fee`() {
        val cryptoTransaction = baseCommand.toCryptoTransaction(cryptoResponse, platformEntity)

        assertThat(cryptoTransaction)
            .usingRecursiveComparison()
            .isEqualTo(
                CryptoTransaction(
                    idempotencyKey = baseCommand.idempotencyKey,
                    cryptoInfo = CryptoInfo(
                        coinGeckoId = coinGeckoId,
                        coinMarketCapId = coinMarketCapId,
                        ticker = "BTC",
                        name = "Bitcoin",
                        image = "https://example.com/bitcoin.png",
                    ),
                    unitPrice = unitPrice,
                    quantity = baseQuantity,
                    currency = "tether",
                    cryptoFee = null,
                    transactionType = TransactionType.BUY,
                    exchange = "BINANCE",
                    date = occurredAt,
                )
            )
    }

    @Test
    fun `should map command to crypto transaction with fee`() {
        val feeCommand = FeeCommand(
            amount = BigDecimal("0.01"),
            asset = CryptoReference("bitcoin", 1L),
            deductedFromReceivedAmount = true,
        )
        val commandWithFee = baseCommand.copy(fee = feeCommand)

        val cryptoTransaction = commandWithFee.toCryptoTransaction(cryptoResponse, platformEntity)

        assertThat(cryptoTransaction.cryptoFee)
            .usingRecursiveComparison()
            .isEqualTo(
                CryptoFee(
                    quantity = BigDecimal("0.01"),
                    coinGeckoId = "bitcoin",
                    coinMarketCapId = 1L,
                )
            )
    }

    @Test
    fun `should map transaction request to command without fee`() {
        val command = transactionRequest.toCommand("mapper-test-key")

        assertThat(command).isEqualTo(baseCommand)
    }

    @Test
    fun `should map transaction request and fee to command`() {
        val feeRequest = FeeRequest(
            amount = BigDecimal("0.01"),
            asset = AssetRequest("bitcoin", 1L),
            deductedFromReceivedAmount = true,
        )

        val command = transactionRequest.copy(fee = feeRequest).toCommand("mapper-test-key")

        assertThat(command).isEqualTo(
            baseCommand.copy(
                fee = FeeCommand(
                    amount = BigDecimal("0.01"),
                    asset = CryptoReference("bitcoin", 1L),
                    deductedFromReceivedAmount = true,
                )
            )
        )
    }
}
