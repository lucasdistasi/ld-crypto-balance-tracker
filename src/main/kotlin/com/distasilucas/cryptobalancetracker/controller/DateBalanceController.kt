package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.DateBalanceControllerAPI
import com.distasilucas.cryptobalancetracker.model.DateRange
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
@RequestMapping("/v1/insights")
class DateBalanceController(
    private val dateBalanceService: DateBalanceService,
) : DateBalanceControllerAPI {

    @GetMapping("/dates-balances")
    override fun retrieveDatesBalance(
        @RequestParam(name = "dateRange", defaultValue = "ONE_WEEK") dateRange: DateRange,
    ): ResponseEntity<HistoricalBalanceResponse> =
        ResponseEntity.ok(dateBalanceService.retrieveDatesBalance(dateRange))
}
