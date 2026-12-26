package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.constants.CEX_PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.CRYPTO_TRANSACTION_HOLDINGS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_BY_ID_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORM_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_BALANCE_INSIGHTS_CACHE
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_CACHE
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.mapper.toModel
import com.distasilucas.cryptobalancetracker.model.Platform
import com.distasilucas.cryptobalancetracker.model.PlatformManagement
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.model.command.PlatformCommand
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.cache.annotation.CacheEvict
import org.springframework.cache.annotation.Cacheable
import org.springframework.cache.annotation.Caching
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

@Service
class PlatformService(
    private val platformRepository: PlatformRepository
) {

    private val log = KotlinLogging.logger("PlatformService")

    @Caching(
        evict = [
            CacheEvict(cacheNames = [PLATFORMS_CACHE], allEntries = true),
            CacheEvict(cacheNames = [PLATFORMS_BALANCE_INSIGHTS_CACHE], allEntries = true),
        ],
    )
    fun savePlatform(command: PlatformCommand): PlatformManagement {
        log.debug { "Saving platform $command" }

        val name = command.name
        val platform = platformRepository.findByNameIgnoreCase(name)

        if (platform != null) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Platform with name '${platform.name}' already exists")
        }

        val savedPlatform = platformRepository.save(PlatformEntity(name, command.type.name)).toModel()
        log.debug { "Platform with name '${savedPlatform.name}' saved successfully" }

        return toManagement(savedPlatform, hasAssociatedHoldings = false)
    }

    @Cacheable(cacheNames = [PLATFORMS_CACHE], sync = true)
    fun getAllPlatforms(): List<PlatformEntity> {
        log.debug { "Retrieving all platforms" }
        return platformRepository.findAll()
    }

    @Cacheable(cacheNames = [PLATFORM_BY_ID_CACHE], key = "#id.toString()", sync = true)
    fun getPlatformEntityByIdOrThrow(id: UUID): PlatformEntity {
        log.debug { "Retrieving platform with id $id" }

        return findPlatformEntityOrThrow(id)
    }

    fun getPlatformForManagementOrThrow(id: UUID): PlatformManagement {
        log.debug { "Retrieving platform management details with id $id" }

        val platform = findPlatformEntityOrThrow(id)
        val hasAssociatedHoldings = platformRepository.hasAssociatedHoldings(id)

        return toManagement(platform.toModel(), hasAssociatedHoldings)
    }

    fun getAllPlatformsForManagement(): List<PlatformManagement> {
        log.debug { "Retrieving all platforms for management" }

        val platforms = platformRepository.findAll().map(PlatformEntity::toModel)
        if (platforms.isEmpty()) return emptyList()

        val platformIdsWithHoldings = platformRepository.findPlatformIdsWithAssociatedHoldings(
            platforms.map(Platform::id),
        )

        return platforms.map { platform ->
            toManagement(platform, platform.id in platformIdsWithHoldings)
        }
    }

    @Transactional
    fun getPlatformEntityForUpdateOrThrow(id: UUID): PlatformEntity =
        platformRepository.findByIdForUpdate(id)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $id not found")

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
            CacheEvict(cacheNames = [PLATFORMS_BALANCE_INSIGHTS_CACHE], allEntries = true),
            CacheEvict(cacheNames = [PLATFORM_BY_ID_CACHE], key = "#id.toString()"),
            CacheEvict(cacheNames = [PLATFORM_INSIGHTS_CACHE], key = "#id.toString()"),
            CacheEvict(cacheNames = [CEX_PLATFORM_BY_ID_CACHE], key = "#id.toString()"),
        ]
    )
    @Transactional
    fun updatePlatform(id: UUID, command: PlatformCommand): PlatformManagement {
        log.debug { "Updating platform with id $id" }

        val platform = platformRepository.findByIdForUpdate(id)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $id not found")

        if (platformRepository.hasAssociatedHoldings(id)) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Platform with id $id has associated crypto holdings and cannot be updated"
            )
        }

        val name = command.name
        val normalizedName = name.uppercase()
        val type = command.type.name

        if (normalizedName == platform.name && type == platform.type) {
            log.debug { "Platform with id $id already has the requested values" }
            return toManagement(platform.toModel(), hasAssociatedHoldings = false)
        }

        if (normalizedName != platform.name) {
            val existingPlatform = platformRepository.findByNameIgnoreCaseAndIdNot(name, id)
            if (existingPlatform != null) {
                throw ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Platform with name '${existingPlatform.name}' already exists"
                )
            }
        }

        platform.name = normalizedName
        platform.type = type

        val updatedPlatform = platformRepository.save(platform).toModel()
        log.debug { "Updated platform with id $id" }

        return toManagement(updatedPlatform, hasAssociatedHoldings = false)
    }

    @Caching(
        evict = [
            CacheEvict(cacheNames = [PLATFORMS_CACHE], allEntries = true),
            CacheEvict(cacheNames = [PLATFORMS_BALANCE_INSIGHTS_CACHE], allEntries = true),
            CacheEvict(cacheNames = [PLATFORM_BY_ID_CACHE], key = "#id.toString()"),
            CacheEvict(cacheNames = [PLATFORM_INSIGHTS_CACHE], key = "#id.toString()"),
            CacheEvict(cacheNames = [CEX_PLATFORM_BY_ID_CACHE], key = "#id.toString()"),
            CacheEvict(cacheNames = [CRYPTO_TRANSACTION_HOLDINGS_CACHE], key = "#id.toString()"),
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

    private fun toManagement(platform: Platform, hasAssociatedHoldings: Boolean): PlatformManagement {
        val canManage = !hasAssociatedHoldings
        return PlatformManagement(
            platform = platform,
            canEdit = canManage,
            canDelete = canManage,
        )
    }

    private fun findPlatformEntityOrThrow(id: UUID): PlatformEntity =
        platformRepository.findById(id)
            .orElseThrow { ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $id not found") }
}
