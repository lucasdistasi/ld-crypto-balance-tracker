package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.IDEMPOTENCY_KEY_HEADER
import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoTransferControllerAPI
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.model.request.CryptoTransferRequest
import com.distasilucas.cryptobalancetracker.service.CryptoTransferService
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
class CryptoTransferController(
    private val cryptoTransferService: CryptoTransferService,
) : CryptoTransferControllerAPI {

    @PostMapping("/transfers")
    override fun transfer(
        @RequestHeader(IDEMPOTENCY_KEY_HEADER) idempotencyKey: String,
        @RequestBody request: CryptoTransferRequest,
    ): ResponseEntity<Void> {
        cryptoTransferService.transfer(request.toCommand(idempotencyKey))
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build()
    }
}
