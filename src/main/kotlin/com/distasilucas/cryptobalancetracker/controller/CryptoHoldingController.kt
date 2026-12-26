package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoHoldingControllerAPI
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.mapper.toResponse
import com.distasilucas.cryptobalancetracker.mapper.toTransactionHoldingResponse
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoCatalogResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingDetailsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingResponse
import com.distasilucas.cryptobalancetracker.model.response.TransactionHoldingsResponse
import com.distasilucas.cryptobalancetracker.service.CryptoHoldingService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@Validated
@RestController
@RequestMapping("/v1/cryptos")
class CryptoHoldingController(
    private val cryptoHoldingService: CryptoHoldingService,
) : CryptoHoldingControllerAPI {

    @GetMapping("/{holdingId}")
    override fun getHoldingById(
        @PathVariable holdingId: UUID,
    ): ResponseEntity<CryptoHoldingDetailsResponse> {
        val holding = cryptoHoldingService.getHoldingById(holdingId)

        return ResponseEntity.ok(holding.toResponse())
    }

    @GetMapping("/catalog")
    override fun getCryptoCatalog(
        @RequestParam("platformId", required = false) platformId: UUID?,
        @RequestParam("includeTracked", required = false, defaultValue = "false") includeTracked: Boolean,
    ): ResponseEntity<CryptoCatalogResponse> =
        ResponseEntity.ok(cryptoHoldingService.getCryptoCatalog(platformId, includeTracked))

    @GetMapping("/stablecoins")
    override fun getStablecoinCatalog(
        @RequestParam("platformId", required = false) platformId: UUID?,
    ): ResponseEntity<CryptoCatalogResponse> =
        ResponseEntity.ok(cryptoHoldingService.getStablecoinCatalog(platformId))

    @GetMapping("/transaction-holdings")
    override fun getTransactionHoldings(
        @RequestParam("platformId") platformId: UUID,
    ): ResponseEntity<TransactionHoldingsResponse> {
        val holdings = cryptoHoldingService.getTransactionHoldings(platformId)
        val response = TransactionHoldingsResponse(
            sellableHoldings = holdings.sellableHoldings.map { it.toTransactionHoldingResponse() },
            stablecoinHoldings = holdings.stablecoinHoldings.map { it.toTransactionHoldingResponse() },
        )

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
