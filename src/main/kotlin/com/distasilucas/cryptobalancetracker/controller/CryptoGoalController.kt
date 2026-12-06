package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.constants.GOAL_PAGE_MIN
import com.distasilucas.cryptobalancetracker.constants.GOAL_PAGE_MIN_MESSAGE
import com.distasilucas.cryptobalancetracker.constants.GOAL_PAGE_SIZE_MAX
import com.distasilucas.cryptobalancetracker.constants.GOAL_PAGE_SIZE_MAX_MESSAGE
import com.distasilucas.cryptobalancetracker.constants.GOAL_PAGE_SIZE_MIN
import com.distasilucas.cryptobalancetracker.constants.GOAL_PAGE_SIZE_MIN_MESSAGE
import com.distasilucas.cryptobalancetracker.controller.swagger.CryptoGoalControllerAPI
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.mapper.toResponse
import com.distasilucas.cryptobalancetracker.model.request.CreateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.request.UpdateCryptoGoalRequest
import com.distasilucas.cryptobalancetracker.model.response.CryptoGoalResponse
import com.distasilucas.cryptobalancetracker.model.response.PageCryptoGoalResponse
import com.distasilucas.cryptobalancetracker.service.CryptoGoalService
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
@RequestMapping("/v1/goals")
class CryptoGoalController(
    private val cryptoGoalService: CryptoGoalService,
) : CryptoGoalControllerAPI {

    @GetMapping
    override fun getGoals(
        @RequestParam(defaultValue = "0")
        @Min(value = GOAL_PAGE_MIN, message = GOAL_PAGE_MIN_MESSAGE)
        page: Int,
        @RequestParam(defaultValue = "10")
        @Min(value = GOAL_PAGE_SIZE_MIN, message = GOAL_PAGE_SIZE_MIN_MESSAGE)
        @Max(value = GOAL_PAGE_SIZE_MAX, message = GOAL_PAGE_SIZE_MAX_MESSAGE)
        size: Int,
    ): ResponseEntity<PageCryptoGoalResponse> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "coinGeckoId"))
        return ResponseEntity.ok(cryptoGoalService.getGoals(pageable))
    }

    @GetMapping("/{goalId}")
    override fun getGoalById(@PathVariable goalId: UUID): ResponseEntity<CryptoGoalResponse> {
        val goal = cryptoGoalService.getGoalById(goalId)
        return ResponseEntity.ok(goal.toResponse())
    }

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
