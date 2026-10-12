package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.util.*

@Service
class PlatformService(
    private val platformRepository: PlatformRepository
) {

    private val log = KotlinLogging.logger("PlatformService")

    fun savePlatform(platformRequest: PlatformRequest): PlatformEntity {
        log.debug { "Saving platform $platformRequest" }

        val name = platformRequest.name!!
        val platform = platformRepository.findByNameIgnoreCase(name)

        if (platform != null) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Platform with name '${platform.name}' already exists")
        }

        val platformEntity = platformRepository.save(PlatformEntity(name, platformRequest.type.name))
        log.debug { "Platform with name '${platformEntity.name}' saved successfully" }

        return platformEntity
    }

    fun getPlatformEntityByIdOrThrow(id: UUID): PlatformEntity {
        log.debug { "Retrieving platform with id $id" }

        return platformRepository.findById(id)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $id not found") }
    }

    fun getCEXPlatformOrThrow(id: UUID): PlatformEntity {
        val platform = platformRepository.findById(id)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $id not found") }

        if (platform.type != PlatformType.CEX.name) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "CEX Platform with id $id not found")
        }

        return platform
    }
}
