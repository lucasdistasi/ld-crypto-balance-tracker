package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.PortfolioInsightsControllerAPI
import com.distasilucas.cryptobalancetracker.model.response.InsightsSummaryResponse
import com.distasilucas.cryptobalancetracker.service.PortfolioInsightsService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1/insights")
class PortfolioInsightsController(
    private val portfolioInsightsService: PortfolioInsightsService,
) : PortfolioInsightsControllerAPI {

    @GetMapping
    override fun retrieveInsightsSummary(): ResponseEntity<InsightsSummaryResponse> =
        ResponseEntity.ok(portfolioInsightsService.retrieveInsightsSummary())
}
