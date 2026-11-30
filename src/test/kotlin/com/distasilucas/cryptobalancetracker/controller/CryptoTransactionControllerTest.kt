package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.model.TransactionType
import com.distasilucas.cryptobalancetracker.model.command.CryptoReference
import com.distasilucas.cryptobalancetracker.model.command.FeeCommand
import com.distasilucas.cryptobalancetracker.model.command.RecordCryptoTransactionCommand
import com.distasilucas.cryptobalancetracker.model.request.AssetRequest
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransactionRequest
import com.distasilucas.cryptobalancetracker.model.request.FeeRequest
import com.distasilucas.cryptobalancetracker.service.CryptoTransactionService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.UUID

class CryptoTransactionControllerTest {

    private val cryptoTransactionServiceMock = mockk<CryptoTransactionService>()
    private val controller = CryptoTransactionController(cryptoTransactionServiceMock)

    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")
    private val occurredAt = LocalDateTime.of(2026, 10, 14, 12, 0)

    @Test
    fun `should create transaction without fee and return 201 with no body`() {
        val request = CryptoTransactionRequest(
            platformId = platformId,
            side = TransactionType.BUY,
            occurredAt = occurredAt,
            baseAsset = AssetRequest("bitcoin", 1L),
            quoteAsset = AssetRequest("tether", 825L),
            baseQuantity = BigDecimal("0.5"),
            quoteAmount = BigDecimal("25000"),
            unitPrice = BigDecimal("50000"),
            fee = null,
        )
        val command = RecordCryptoTransactionCommand(
            idempotencyKey = "controller-test-key",
            crypto = CryptoReference("bitcoin", 1L),
            stablecoin = CryptoReference("tether", 825L),
            baseQuantity = BigDecimal("0.5"),
            quoteAmount = BigDecimal("25000"),
            unitPrice = BigDecimal("50000"),
            platformId = platformId,
            occurredAt = occurredAt,
            side = TransactionType.BUY,
            fee = null,
        )
        every { cryptoTransactionServiceMock.makeCEXTransaction(command) } returns Unit

        val response = controller.makeCEXTransaction("controller-test-key", request)

        assertThat(response).isEqualTo(ResponseEntity.status(HttpStatus.CREATED).build<Void>())
        verify(exactly = 1) { cryptoTransactionServiceMock.makeCEXTransaction(command) }
    }

    @Test
    fun `should create transaction with fee and return 201 with no body`() {
        val request = CryptoTransactionRequest(
            platformId = platformId,
            side = TransactionType.BUY,
            occurredAt = occurredAt,
            baseAsset = AssetRequest("ethereum", 1027L),
            quoteAsset = AssetRequest("tether", 825L),
            baseQuantity = BigDecimal("0.0158"),
            quoteAmount = BigDecimal("25.89"),
            unitPrice = BigDecimal("1639"),
            fee = FeeRequest(
                amount = BigDecimal("0.0000158"),
                asset = AssetRequest("ethereum", 1027L),
                deductedFromReceivedAmount = true,
            ),
        )
        val command = RecordCryptoTransactionCommand(
            idempotencyKey = "controller-test-key",
            crypto = CryptoReference("ethereum", 1027L),
            stablecoin = CryptoReference("tether", 825L),
            baseQuantity = BigDecimal("0.0158"),
            quoteAmount = BigDecimal("25.89"),
            unitPrice = BigDecimal("1639"),
            platformId = platformId,
            occurredAt = occurredAt,
            side = TransactionType.BUY,
            fee = FeeCommand(
                amount = BigDecimal("0.0000158"),
                asset = CryptoReference("ethereum", 1027L),
                deductedFromReceivedAmount = true,
            ),
        )
        every { cryptoTransactionServiceMock.makeCEXTransaction(command) } returns Unit

        val response = controller.makeCEXTransaction("controller-test-key", request)

        assertThat(response).isEqualTo(ResponseEntity.status(HttpStatus.CREATED).build<Void>())
        verify(exactly = 1) { cryptoTransactionServiceMock.makeCEXTransaction(command) }
    }
}
