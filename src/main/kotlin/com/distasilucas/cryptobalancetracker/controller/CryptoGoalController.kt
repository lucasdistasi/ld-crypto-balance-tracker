package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoGoalControllerAPI
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.mapper.toResponse
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalResponse
import com.distasilucas.cryptobalancetracker.service.CryptoGoalService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@Validated
@RestController
@RequestMapping("/v1/goals")
class CryptoGoalController(
    private val cryptoGoalService: CryptoGoalService,
) : CryptoGoalControllerAPI {

    @PostMapping
    override fun saveGoal(
        @Valid @RequestBody request: CreateCryptoGoalRequest,
    ): ResponseEntity<CryptoGoalResponse> {
        val goal = cryptoGoalService.saveGoal(request.toCommand())
        return ResponseEntity.status(HttpStatus.CREATED).body(goal.toResponse())
    }

    @PatchMapping("/{goalId}")
    override fun updateGoal(
        @PathVariable goalId: UUID,
        @Valid @RequestBody request: UpdateCryptoGoalRequest,
    ): ResponseEntity<CryptoGoalResponse> {
        val goal = cryptoGoalService.updateGoal(goalId, request.toCommand())
        return ResponseEntity.ok(goal.toResponse())
    }

    @DeleteMapping("/{goalId}")
    override fun deleteGoal(@PathVariable goalId: UUID): ResponseEntity<Unit> {
        cryptoGoalService.deleteGoal(goalId)
        return ResponseEntity.noContent().build()
    }
}
