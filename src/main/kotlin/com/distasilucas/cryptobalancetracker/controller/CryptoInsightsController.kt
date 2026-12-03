package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoInsightsControllerAPI
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.service.CryptoInsightsService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1")
class CryptoInsightsController(
    private val cryptoInsightsService: CryptoInsightsService,
) : CryptoInsightsControllerAPI {

    @GetMapping("/top-cryptos")
    override fun retrieveTopCryptos(): ResponseEntity<List<TopCryptoBalanceResponse>> {
        val topCryptos = cryptoInsightsService.retrieveTopCryptos()
        return if (topCryptos.isEmpty()) ResponseEntity.noContent().build() else ResponseEntity.ok(topCryptos)
    }
}
