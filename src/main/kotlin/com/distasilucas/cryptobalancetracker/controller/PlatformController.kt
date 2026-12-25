package com.distasilucas.cryptobalancetracker.controller

import com.distasilucas.cryptobalancetracker.controller.swagger.PlatformControllerAPI
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.mapper.toCommand
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.model.response.PlatformResponse
import com.distasilucas.cryptobalancetracker.service.PlatformService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@Validated
@RestController
@RequestMapping("/v1/platforms")
class PlatformController(
    private val platformService: PlatformService
) : PlatformControllerAPI {

    @GetMapping("/{id}")
    override fun getPlatformById(@PathVariable id: UUID): ResponseEntity<PlatformResponse> {
        val platform = platformService.getPlatformEntityByIdOrThrow(id)
        val response = platform.toResponse(!platformService.hasAssociatedHoldings(id))

        return ResponseEntity.ok(response)
    }

    @GetMapping
    override fun getAllPlatforms(): ResponseEntity<List<PlatformResponse>> {
        val platforms = platformService.getAllPlatforms()

        return if (platforms.isEmpty()) {
            ResponseEntity.noContent().build()
        } else {
            val platformIds = platforms.mapNotNull { it.id }
            val platformIdsWithHoldings = platformService.findPlatformIdsWithAssociatedHoldings(platformIds)
            val response = platforms.map { platform ->
                platform.toResponse(platform.id?.let { it !in platformIdsWithHoldings } ?: false)
            }
            ResponseEntity.ok(response)
        }
    }

    @PostMapping
    override fun savePlatform(
        @Valid @RequestBody platformRequest: PlatformRequest
    ): ResponseEntity<PlatformResponse> {
        val platform = platformService.savePlatform(platformRequest.toCommand())
        val response = platform.toResponse(!platformService.hasAssociatedHoldings(platform.id!!))

        return ResponseEntity.status(HttpStatus.CREATED).body(response)
    }

    @PutMapping("/{id}")
    override fun updatePlatform(
        @PathVariable id: UUID,
        @Valid @RequestBody platformRequest: PlatformRequest
    ): ResponseEntity<PlatformResponse> {
        val platform = platformService.updatePlatform(id, platformRequest.toCommand())
        val response = platform.toResponse(!platformService.hasAssociatedHoldings(platform.id!!))

        return ResponseEntity.ok(response)
    }

    @DeleteMapping("/{id}")
    override fun deletePlatform(@PathVariable id: UUID): ResponseEntity<Unit> {
        platformService.deletePlatform(id)

        return ResponseEntity.noContent().build()
    }

    private fun PlatformEntity.toResponse(canEditAndDelete: Boolean) = PlatformResponse(
        id = id!!,
        name = name,
        type = type,
        canEdit = canEditAndDelete,
        canDelete = canEditAndDelete,
    )
}
