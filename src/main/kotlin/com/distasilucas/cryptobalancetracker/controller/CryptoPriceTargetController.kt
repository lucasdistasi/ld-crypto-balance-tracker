package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.PAGE_MIN
import com.distasilucas.cryptobalancetracker.constants.PAGE_MIN_MESSAGE
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MAX
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MAX_MESSAGE
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MIN
import com.distasilucas.cryptobalancetracker.constants.PAGE_SIZE_MIN_MESSAGE
import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoPriceTargetControllerAPI
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.mapper.toResponse
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.model.response.PageCryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.service.CryptoPriceTargetService
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@Validated
@RestController
@RequestMapping("/v1/price-targets")
class CryptoPriceTargetController(
    private val cryptoPriceTargetService: CryptoPriceTargetService,
) : CryptoPriceTargetControllerAPI {

    @GetMapping
    override fun getPriceTargets(
        @RequestParam(defaultValue = "0")
        @Min(value = PAGE_MIN, message = PAGE_MIN_MESSAGE)
        page: Int,
        @RequestParam(defaultValue = "10")
        @Min(value = PAGE_SIZE_MIN, message = PAGE_SIZE_MIN_MESSAGE)
        @Max(value = PAGE_SIZE_MAX, message = PAGE_SIZE_MAX_MESSAGE)
        size: Int,
    ): ResponseEntity<PageCryptoPriceTargetResponse> {
        val pageable = PageRequest.of(
            page,
            size,
            Sort.by(Sort.Direction.ASC, "coinGeckoId", "targetPrice"),
        )
        return ResponseEntity.ok(cryptoPriceTargetService.getPriceTargets(pageable))
    }

    @PostMapping
    override fun savePriceTarget(
        @Valid @RequestBody request: CreateCryptoPriceTargetRequest,
    ): ResponseEntity<CryptoPriceTargetResponse> {
        val priceTarget = cryptoPriceTargetService.savePriceTarget(request.toCommand())
        return ResponseEntity.status(HttpStatus.CREATED).body(priceTarget.toResponse())
    }

    @GetMapping("/{priceTargetId}")
    override fun getPriceTargetById(@PathVariable priceTargetId: UUID): ResponseEntity<CryptoPriceTargetResponse> {
        val priceTarget = cryptoPriceTargetService.getPriceTargetById(priceTargetId)
        return ResponseEntity.ok(priceTarget.toResponse())
    }

    @PatchMapping("/{priceTargetId}")
    override fun updatePriceTarget(
        @PathVariable
        priceTargetId: UUID,
        @Valid
        @RequestBody
        request: UpdateCryptoPriceTargetRequest,
    ): ResponseEntity<CryptoPriceTargetResponse> {
        val priceTarget = cryptoPriceTargetService.updatePriceTarget(priceTargetId, request.toCommand())
        return ResponseEntity.ok(priceTarget.toResponse())
    }

    @DeleteMapping("/{priceTargetId}")
    override fun deletePriceTarget(@PathVariable priceTargetId: UUID): ResponseEntity<Unit> {
        cryptoPriceTargetService.deletePriceTarget(priceTargetId)
        return ResponseEntity.noContent().build()
    }
}
