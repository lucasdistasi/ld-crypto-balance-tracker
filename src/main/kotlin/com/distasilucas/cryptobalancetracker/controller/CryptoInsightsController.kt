package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoInsightsControllerAPI
import com.distasilucas.cryptobalancetracker.model.response.AllCryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoChangeResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.CryptoInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformBalanceInsightResponse
import com.distasilucas.cryptobalancetracker.model.response.TopCryptoBalanceResponse
import com.distasilucas.cryptobalancetracker.service.CryptoInsightsService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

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

    @GetMapping("/insights/cryptos")
    override fun retrieveAllCryptoInsights(): ResponseEntity<AllCryptoInsightsResponse> =
        ResponseEntity.ok(cryptoInsightsService.retrieveAllCryptoInsights())

    @GetMapping("/insights/cryptos/balances")
    override fun retrieveCryptoDistribution(): ResponseEntity<CryptoDistributionResponse> =
        ResponseEntity.ok(cryptoInsightsService.retrieveCryptoDistribution())

    @GetMapping("/insights/platforms/balances")
    override fun retrievePlatformsDistribution(): ResponseEntity<PlatformDistributionResponse> =
        ResponseEntity.ok(cryptoInsightsService.retrievePlatformsDistribution())

    @GetMapping("/insights/platforms")
    override fun retrievePlatformsBalanceInsights(): ResponseEntity<List<PlatformBalanceInsightResponse>> =
        ResponseEntity.ok(cryptoInsightsService.retrievePlatformsBalanceInsights())

    @GetMapping("/cryptos/change")
    override fun retrieveCryptoChanges(): ResponseEntity<List<CryptoChangeResponse>> {
        val cryptoChanges = cryptoInsightsService.retrieveCryptoChanges()
        return if (cryptoChanges.isEmpty()) ResponseEntity.noContent().build() else ResponseEntity.ok(cryptoChanges)
    }

    @GetMapping("/insights/cryptos/{coingeckoCryptoId}")
    override fun retrieveCryptoInsights(
        @PathVariable coingeckoCryptoId: String,
    ): ResponseEntity<CryptoInsightsResponse> =
        ResponseEntity.ok(cryptoInsightsService.retrieveCryptoInsights(coingeckoCryptoId))

    @GetMapping("/insights/platforms/{platformId}")
    override fun retrievePlatformInsights(
        @PathVariable platformId: UUID,
    ): ResponseEntity<PlatformInsightsResponse> = ResponseEntity.ok(cryptoInsightsService.retrievePlatformInsights(platformId))
}
