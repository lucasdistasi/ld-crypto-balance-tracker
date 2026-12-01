package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.CEX_PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_CACHE
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.cache.annotation.Caching
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.*

@Service
class PlatformService(
    private val platformRepository: PlatformRepository
) {

    private val log = KotlinLogging.logger("PlatformService")

    @CacheEvict(cacheNames = [PLATFORMS_CACHE], allEntries = true)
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

    @Cacheable(cacheNames = [PLATFORMS_CACHE], sync = true)
    fun getAllPlatforms(): List<PlatformEntity> {
        log.debug { "Retrieving all platforms" }
        return platformRepository.findAll()
    }

    @Cacheable(cacheNames = [PLATFORM_BY_ID_CACHE], key = "#id.toString()", sync = true)
    fun getPlatformEntityByIdOrThrow(id: UUID): PlatformEntity {
        log.debug { "Retrieving platform with id $id" }

        return platformRepository.findById(id)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $id not found") }
    }

    @Cacheable(cacheNames = [CEX_PLATFORM_BY_ID_CACHE], key = "#id.toString()", sync = true)
    fun getCEXPlatformOrThrow(id: UUID): PlatformEntity {
        val platform = platformRepository.findById(id)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $id not found") }

        if (platform.type != PlatformType.CEX.name) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "CEX Platform with id $id not found")
        }

        return platform
    }

    @Caching(
        evict = [
            CacheEvict(cacheNames = [PLATFORMS_CACHE], allEntries = true),
            CacheEvict(cacheNames = [PLATFORM_BY_ID_CACHE], key = "#id.toString()"),
            CacheEvict(cacheNames = [CEX_PLATFORM_BY_ID_CACHE], key = "#id.toString()"),
        ]
    )
    @Transactional
    fun deletePlatform(id: UUID) {
        log.debug { "Deleting platform with id $id" }

        val platform = platformRepository.findByIdForUpdate(id)
        if (platform == null) {
            log.debug { "Platform with id $id does not exist; nothing to delete" }
            return
        }

        if (platformRepository.hasAssociatedHoldings(id)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Platform with id $id has associated crypto holdings and cannot be deleted"
            )
        }

        platformRepository.delete(platform)
        log.debug { "Deleted platform with id $id" }
    }
}
