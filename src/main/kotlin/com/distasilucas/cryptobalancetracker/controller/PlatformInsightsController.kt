package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.PlatformInsightsControllerAPI
import com.distasilucas.cryptobalancetracker.model.response.PlatformDistributionResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformInsightsResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformsBalanceInsightsResponse
import com.distasilucas.cryptobalancetracker.service.PlatformInsightsService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/v1/insights/platforms")
class PlatformInsightsController(
    private val platformInsightsService: PlatformInsightsService,
) : PlatformInsightsControllerAPI {

    @GetMapping("/balances")
    override fun retrievePlatformsDistribution(): ResponseEntity<PlatformDistributionResponse> =
        ResponseEntity.ok(platformInsightsService.retrievePlatformsDistribution())

    @GetMapping
    override fun retrievePlatformsBalanceInsights(): ResponseEntity<PlatformsBalanceInsightsResponse> =
        ResponseEntity.ok(platformInsightsService.retrievePlatformsBalanceInsights())

    @GetMapping("/{platformId}")
    override fun retrievePlatformInsights(
        @PathVariable platformId: UUID,
    ): ResponseEntity<PlatformInsightsResponse> = ResponseEntity.ok(platformInsightsService.retrievePlatformInsights(platformId))
}
