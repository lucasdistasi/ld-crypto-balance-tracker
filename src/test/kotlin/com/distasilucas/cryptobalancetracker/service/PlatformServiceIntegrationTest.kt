package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.AbstractIntegrationTest
import com.distasilucas.cryptobalancetracker.constants.PLATFORMS_CACHE
import com.distasilucas.cryptobalancetracker.entity.CryptoHoldingEntity
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.model.command.PlatformCommand
import com.distasilucas.cryptobalancetracker.repository.CryptoHoldingRepository
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.cache.CacheManager
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.math.BigDecimal
import java.util.UUID

class PlatformServiceIntegrationTest : AbstractIntegrationTest() {

    @Autowired
    private lateinit var platformService: PlatformService

    @Autowired
    private lateinit var platformRepository: PlatformRepository

    @Autowired
    private lateinit var cryptoHoldingRepository: CryptoHoldingRepository

    @Autowired
    private lateinit var cacheManager: CacheManager

    @BeforeEach
    fun setUp() {
        cryptoHoldingRepository.deleteAll()
        platformRepository.deleteAll()
        cacheManager.getCache(PLATFORMS_CACHE)?.clear()
    }

    @Test
    fun `should return all platforms`() {
        platformRepository.saveAll(
            listOf(
                PlatformEntity("BINANCE", "CEX"),
                PlatformEntity("LEDGER", "COLD_WALLET")
            )
        )

        val result = platformService.getAllPlatforms()

        assertThat(result).extracting<String> { it.name }.containsExactlyInAnyOrder("BINANCE", "LEDGER")
        assertThat(result).extracting<String> { it.type }.containsExactlyInAnyOrder("CEX", "COLD_WALLET")
    }

    @Test
    fun `should calculate fresh management capabilities when platform list is cached`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))

        platformService.getAllPlatforms()
        val managementBeforeHolding = platformService.getAllPlatformsForManagement().single()
        assertThat(managementBeforeHolding.canEdit).isTrue()
        assertThat(managementBeforeHolding.canDelete).isTrue()

        val holding = cryptoHoldingRepository.save(
            CryptoHoldingEntity(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                holding = BigDecimal.ONE,
                platform = platform,
            )
        )

        val managementWithHolding = platformService.getAllPlatformsForManagement().single()
        assertThat(managementWithHolding.canEdit).isFalse()
        assertThat(managementWithHolding.canDelete).isFalse()

        cryptoHoldingRepository.delete(holding)

        val managementAfterHolding = platformService.getAllPlatformsForManagement().single()
        assertThat(managementAfterHolding.canEdit).isTrue()
        assertThat(managementAfterHolding.canDelete).isTrue()
    }

    @Test
    fun `should save platform when it does not exist`() {
        val result = platformService.savePlatform(PlatformCommand("Binance", PlatformType.CEX))

        assertThat(result.platform.name).isEqualTo("BINANCE")
        assertThat(result.platform.type).isEqualTo(PlatformType.CEX)
        assertThat(result.canEdit).isTrue()
        assertThat(result.canDelete).isTrue()
        assertThat(platformRepository.count()).isEqualTo(1)
        assertThat(platformRepository.findByNameIgnoreCase("Binance")?.type).isEqualTo("CEX")
    }

    @Test
    fun `should throw conflict when platform already exists with different casing`() {
        platformRepository.save(PlatformEntity("binance", "CEX"))

        val exception = assertThrows<ResponseStatusException> {
            platformService.savePlatform(PlatformCommand("BINANCE", PlatformType.CEX))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).isEqualTo("Platform with name 'BINANCE' already exists")
    }

    @Test
    fun `findByNameIgnoreCase should match stored platform regardless of casing`() {
        platformRepository.save(PlatformEntity("Binance", "CEX"))

        assertThat(platformRepository.findByNameIgnoreCase("binance")).isNotNull
        assertThat(platformRepository.findByNameIgnoreCase("BINANCE")).isNotNull
        assertThat(platformRepository.findByNameIgnoreCase("BiNaNcE")).isNotNull
        assertThat(platformRepository.findByNameIgnoreCase("coinbase")).isNull()
    }

    @Test
    fun `should save a different platform without conflict`() {
        platformRepository.save(PlatformEntity("Binance", "CEX"))

        val result = platformService.savePlatform(PlatformCommand("Coinbase", PlatformType.CEX))

        assertThat(result.platform.name).isEqualTo("COINBASE")
        assertThat(result.platform.type).isEqualTo(PlatformType.CEX)
        assertThat(result.canEdit).isTrue()
        assertThat(result.canDelete).isTrue()
        assertThat(platformRepository.count()).isEqualTo(2)
    }

    @Test
    fun `should return platform entity when id exists`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))

        val result = platformService.getPlatformEntityByIdOrThrow(platform.id!!)

        assertThat(result.id).isEqualTo(platform.id)
        assertThat(result.name).isEqualTo("BINANCE")
        assertThat(result.type).isEqualTo("CEX")
    }

    @Test
    fun `should throw not found when platform id does not exist`() {
        val platformId = UUID.randomUUID()

        val exception = assertThrows<ResponseStatusException> {
            platformService.getPlatformEntityByIdOrThrow(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Platform with id $platformId not found")
    }

    @Test
    fun `should return CEX platform when id exists`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))

        val result = platformService.getCEXPlatformOrThrow(platform.id!!)

        assertThat(result.id).isEqualTo(platform.id)
        assertThat(result.name).isEqualTo("BINANCE")
        assertThat(result.type).isEqualTo("CEX")
    }

    @Test
    fun `should throw not found when CEX platform id does not exist`() {
        val platformId = UUID.randomUUID()

        val exception = assertThrows<ResponseStatusException> {
            platformService.getCEXPlatformOrThrow(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Platform with id $platformId not found")
    }

    @Test
    fun `should throw not found when platform is not CEX`() {
        val platform = platformRepository.save(PlatformEntity("LEDGER", "COLD_WALLET"))

        val exception = assertThrows<ResponseStatusException> {
            platformService.getCEXPlatformOrThrow(platform.id!!)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("CEX Platform with id ${platform.id} not found")
    }

    @Test
    fun `should update platform name and type`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))

        val result = platformService.updatePlatform(
            platform.id!!,
            PlatformCommand("Coinbase", PlatformType.DEX)
        )

        assertThat(result.platform.id).isEqualTo(platform.id)
        assertThat(result.platform.name).isEqualTo("COINBASE")
        assertThat(result.platform.type).isEqualTo(PlatformType.DEX)
        assertThat(result.canEdit).isTrue()
        assertThat(result.canDelete).isTrue()

        val platformEntity = platformRepository.findById(platform.id!!).get()
        assertThat(platformEntity.name).isEqualTo("COINBASE")
        assertThat(platformEntity.type).isEqualTo("DEX")
    }

    @Test
    fun `should throw not found when updating an absent platform`() {
        val platformId = UUID.randomUUID()

        val exception = assertThrows<ResponseStatusException> {
            platformService.updatePlatform(platformId, PlatformCommand("Coinbase", PlatformType.DEX))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Platform with id $platformId not found")
    }

    @Test
    fun `should throw conflict when updating platform to another platform's name`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))
        platformRepository.save(PlatformEntity("COINBASE", "DEX"))

        val exception = assertThrows<ResponseStatusException> {
            platformService.updatePlatform(platform.id!!, PlatformCommand("Coinbase", PlatformType.CEX))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).isEqualTo("Platform with name 'COINBASE' already exists")
        assertThat(platformRepository.findById(platform.id!!).get().name).isEqualTo("BINANCE")
    }

    @Test
    fun `should throw conflict when updating a platform with holdings`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))
        cryptoHoldingRepository.save(
            CryptoHoldingEntity(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                holding = BigDecimal.ONE,
                platform = platform,
            )
        )

        val exception = assertThrows<ResponseStatusException> {
            platformService.updatePlatform(platform.id!!, PlatformCommand("Coinbase", PlatformType.DEX))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).isEqualTo("Platform with id ${platform.id} has associated crypto holdings and cannot be updated")
        assertThat(platformRepository.findById(platform.id!!).get().name).isEqualTo("BINANCE")
        assertThat(platformRepository.findById(platform.id!!).get().type).isEqualTo("CEX")
    }

    @Test
    fun `should delete platform when it has no holdings`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))

        platformService.deletePlatform(platform.id!!)

        assertThat(platformRepository.findById(platform.id!!)).isEmpty
    }

    @Test
    fun `should not delete platform when it has holdings`() {
        val platform = platformRepository.save(PlatformEntity("BINANCE", "CEX"))
        cryptoHoldingRepository.save(
            CryptoHoldingEntity(
                coinGeckoId = "bitcoin",
                coinMarketCapId = 1L,
                holding = BigDecimal("0.123"),
                platform = platform,
            )
        )

        val exception = assertThrows<ResponseStatusException> {
            platformService.deletePlatform(platform.id!!)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(platformRepository.findById(platform.id!!)).isPresent
        assertThat(cryptoHoldingRepository.count()).isEqualTo(1)
    }

    @Test
    fun `should allow deleting a platform that is already absent`() {
        platformService.deletePlatform(UUID.randomUUID())
    }
}
