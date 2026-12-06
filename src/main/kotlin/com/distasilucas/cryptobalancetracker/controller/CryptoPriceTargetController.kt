package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoPriceTargetControllerAPI
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.mapper.toResponse
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoPriceTargetRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoPriceTargetResponse
import com.distasilucas.cryptobalancetracker.service.CryptoPriceTargetService
import jakarta.validation.Valid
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
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@Validated
@RestController
@RequestMapping("/v1/price-targets")
class CryptoPriceTargetController(
    private val cryptoPriceTargetService: CryptoPriceTargetService,
) : CryptoPriceTargetControllerAPI {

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
