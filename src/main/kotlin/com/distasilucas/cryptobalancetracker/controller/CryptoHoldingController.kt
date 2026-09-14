package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoHoldingControllerAPI
import com.distasilucas.cryptobalancetracker.model.request.StablecoinHoldingRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoHoldingResponse
import com.distasilucas.cryptobalancetracker.service.CryptoHoldingService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Validated
@RestController
@RequestMapping("/v1/cryptos")
class CryptoHoldingController(
    private val cryptoHoldingService: CryptoHoldingService,
) : CryptoHoldingControllerAPI {

    @PostMapping("/stablecoins")
    override fun upsertStablecoinHolding(
        @Valid @RequestBody request: StablecoinHoldingRequest,
    ): ResponseEntity<CryptoHoldingResponse> {
        val holding = cryptoHoldingService.upsertStablecoinHolding(request)
        val response = CryptoHoldingResponse(
            id = holding.id!!,
            coinGeckoId = holding.coinGeckoId,
            coinMarketCapId = holding.coinMarketCapId,
            holding = holding.holding,
            platformId = holding.platform.id!!,
        )

        return ResponseEntity.status(HttpStatus.CREATED).body(response)
    }
}
