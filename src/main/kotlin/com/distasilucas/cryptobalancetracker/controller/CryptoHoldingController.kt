package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoHoldingControllerAPI
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.mapper.toResponse
import com.distasilucas.cryptobalancetracker.mapper.toTransactionHoldingResponse
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingResponse
import com.distasilucas.cryptobalancetracker.model.response.TransactionHoldingsResponse
import com.distasilucas.cryptobalancetracker.service.CryptoHoldingService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.*

@Validated
@RestController
@RequestMapping("/v1/cryptos")
class CryptoHoldingController(
    private val cryptoHoldingService: CryptoHoldingService,
) : CryptoHoldingControllerAPI {

    @GetMapping("/transaction-holdings")
    override fun getPlatformHoldings(
        @RequestParam("platformId") platformId: UUID,
    ): ResponseEntity<TransactionHoldingsResponse> {
        val sellableHoldings =
            cryptoHoldingService.getSellableHoldings(platformId).map { it.toTransactionHoldingResponse() }
        val stablecoinHoldings =
            cryptoHoldingService.getStablecoinHoldings(platformId).map { it.toTransactionHoldingResponse() }
        val response = TransactionHoldingsResponse(sellableHoldings, stablecoinHoldings)

        return ResponseEntity.ok(response)
    }

    @PutMapping("/stablecoins")
    override fun upsertStablecoinHolding(
        @Valid @RequestBody request: StablecoinHoldingRequest,
    ): ResponseEntity<CryptoHoldingResponse> {
        val holding = cryptoHoldingService.upsertStablecoinHolding(request.toCommand())

        return ResponseEntity.status(HttpStatus.OK).body(holding.toResponse())
    }
}
