package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_HEADER
import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoTransactionControllerAPI
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransactionRequest
import com.distasilucas.cryptobalancetracker.service.CryptoTransactionService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Validated
@RestController
@RequestMapping("/v1/cryptos")
class CryptoTransactionController(
    private val cryptoTransactionService: CryptoTransactionService,
) : CryptoTransactionControllerAPI {

    @PostMapping("/transactions")
    override fun makeCEXTransaction(
        @RequestHeader(IDEMPOTENCY_KEY_HEADER) idempotencyKey: String,
        @RequestBody request: CryptoTransactionRequest,
    ): ResponseEntity<Void> {
        cryptoTransactionService.makeCEXTransaction(request.toCommand(idempotencyKey))
        return ResponseEntity.status(HttpStatus.CREATED).build()
    }
}
