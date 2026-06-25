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
        val name = platformRequest.name!!.uppercase()
        val platformExists = platformRepository.findByNameIgnoreCase(name)

        if (platformExists != null) {
            log.info { "Platform with name $name already exists" }
            throw ResponseStatusException(HttpStatus.CONFLICT, "Platform with name '$name' already exists")
        }

        val platform = platformRepository.save(PlatformEntity(name))
        log.info { "Platform with name $name saved successfully" }

        return platform
    }
}
