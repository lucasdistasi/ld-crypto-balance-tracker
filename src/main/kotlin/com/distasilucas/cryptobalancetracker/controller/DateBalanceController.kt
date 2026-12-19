package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.DateBalanceControllerAPI
import com.distasilucas.cryptobalancetracker.model.DateRange
import com.distasilucas.cryptobalancetracker.model.response.BalanceSummaryResponse
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBtcBalanceResponse
import com.distasilucas.cryptobalancetracker.model.response.HistoricalBalanceResponse
import com.distasilucas.cryptobalancetracker.service.DateBalanceService
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@Validated
@RestController
@RequestMapping("/v1")
class DateBalanceController(
    private val dateBalanceService: DateBalanceService,
) : DateBalanceControllerAPI {

    @GetMapping("/total-balance")
    override fun retrieveBalanceSummary(): ResponseEntity<BalanceSummaryResponse> {
        val response = dateBalanceService.retrieveBalanceSummary()
        return if (response == null) ResponseEntity.noContent().build() else ResponseEntity.ok(response)
    }

    @GetMapping("/insights/dates-balances")
    override fun retrieveDatesBalance(
        @RequestParam(name = "dateRange", defaultValue = "ONE_WEEK") dateRange: DateRange,
    ): ResponseEntity<HistoricalBalanceResponse> = ResponseEntity.ok(dateBalanceService.retrieveDatesBalance(dateRange))

    @GetMapping("/insights/btc-dates-balances")
    override fun retrieveBtcDatesBalance(
        @RequestParam(name = "dateRange", defaultValue = "ONE_WEEK") dateRange: DateRange,
    ): ResponseEntity<HistoricalBtcBalanceResponse> =
        ResponseEntity.ok(dateBalanceService.retrieveBtcDatesBalance(dateRange))
}
