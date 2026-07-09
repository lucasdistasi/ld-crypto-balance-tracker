package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class PlatformService(
    private val platformRepository: PlatformRepository
) {

    private val log = KotlinLogging.logger("PlatformService")

    fun savePlatform(platformRequest: PlatformRequest): PlatformEntity {
        log.info { "Saving platform $platformRequest" }

        val name = platformRequest.name!!
        val platformExists = platformRepository.findByNameIgnoreCase(name)

        if (platformExists != null) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Platform with name '${platformExists.name}' already exists")
        }

        val platformEntity = platformRepository.save(PlatformEntity(name))
        log.info { "Platform with name '${platformEntity.name}' saved successfully" }

        return platformEntity
    }
}
