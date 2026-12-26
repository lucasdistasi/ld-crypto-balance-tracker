package com.distasilucas.cryptobalancetracker.service

import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.Platform
import com.distasilucas.cryptobalancetracker.model.PlatformManagement
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.model.command.PlatformCommand
import com.distasilucas.cryptobalancetracker.repository.PlatformRepository
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifySequence
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.util.Optional
import java.util.UUID

class PlatformServiceTest {

    private val platformRepositoryMock = mockk<PlatformRepository>()
    private val platformService = PlatformService(platformRepositoryMock)

    private val platformId = UUID.fromString("123e4567-e89b-12d3-a456-426614174000")

    @Test
    fun `should return all platforms`() {
        val savedPlatforms = listOf(
            PlatformEntity(UUID.randomUUID(), "BINANCE", "CEX"),
            PlatformEntity(UUID.randomUUID(), "LEDGER", "COLD_WALLET")
        )

        every { platformRepositoryMock.findAll() } returns savedPlatforms

        val platforms = platformService.getAllPlatforms()

        assertThat(platforms).isEqualTo(savedPlatforms)
        verify(exactly = 1) { platformRepositoryMock.findAll() }
    }

    @Test
    fun `should save platform when it does not exist`() {
        val command = PlatformCommand("BINANCE", PlatformType.CEX)
        val platformEntity = PlatformEntity(platformId, "BINANCE", "CEX")
        val entitySlot = slot<PlatformEntity>()

        every { platformRepositoryMock.findByNameIgnoreCase("BINANCE") } returns null
        every { platformRepositoryMock.save(capture(entitySlot)) } returns platformEntity

        val result = platformService.savePlatform(command)

        assertThat(result.platform).isEqualTo(Platform(platformId, "BINANCE", PlatformType.CEX))
        assertThat(result.canEdit).isTrue()
        assertThat(result.canDelete).isTrue()
        assertThat(entitySlot.captured.name).isEqualTo("BINANCE")
        assertThat(entitySlot.captured.type).isEqualTo("CEX")
        verify(exactly = 1) { platformRepositoryMock.save(entitySlot.captured) }
    }

    @Test
    fun `should throw ResponseStatusException with Conflict when platform already exists`() {
        val command = PlatformCommand("BINANCE", PlatformType.CEX)
        val existingPlatform = PlatformEntity("BINANCE", "CEX")

        every { platformRepositoryMock.findByNameIgnoreCase("BINANCE") } returns existingPlatform

        val exception = assertThrows<ResponseStatusException> {
            platformService.savePlatform(command)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).isEqualTo("Platform with name 'BINANCE' already exists")
        verify(exactly = 0) { platformRepositoryMock.save(any()) }
    }

    @Test
    fun `should return platform entity when id exists`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")
        every { platformRepositoryMock.findById(platformId) } returns Optional.of(platform)

        assertThat(platformService.getPlatformEntityByIdOrThrow(platformId)).isSameAs(platform)
        verify(exactly = 1) { platformRepositoryMock.findById(platformId) }
    }

    @Test
    fun `should throw NOT_FOUND when platform id does not exist`() {
        every { platformRepositoryMock.findById(platformId) } returns Optional.empty()

        val exception = assertThrows<ResponseStatusException> {
            platformService.getPlatformEntityByIdOrThrow(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Platform with id $platformId not found")
    }

    @Test
    fun `should return management details with actions disabled when platform has holdings`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")

        every { platformRepositoryMock.findById(platformId) } returns Optional.of(platform)
        every { platformRepositoryMock.hasAssociatedHoldings(platformId) } returns true

        val result = platformService.getPlatformForManagementOrThrow(platformId)

        assertThat(result).isEqualTo(
            PlatformManagement(
                Platform(platformId, "BINANCE", PlatformType.CEX),
                canEdit = false,
                canDelete = false,
            ),
        )
        verifySequence {
            platformRepositoryMock.findById(platformId)
            platformRepositoryMock.hasAssociatedHoldings(platformId)
        }
    }

    @Test
    fun `should return locked platform entity when id exists`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")

        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns platform

        assertThat(platformService.getPlatformEntityForUpdateOrThrow(platformId)).isSameAs(platform)
        verify(exactly = 1) { platformRepositoryMock.findByIdForUpdate(platformId) }
    }

    @Test
    fun `should throw NOT_FOUND when locked platform id does not exist`() {
        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns null

        val exception = assertThrows<ResponseStatusException> {
            platformService.getPlatformEntityForUpdateOrThrow(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Platform with id $platformId not found")
        verify(exactly = 1) { platformRepositoryMock.findByIdForUpdate(platformId) }
    }

    @Test
    fun `should return CEX platform when id exists`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")

        every { platformRepositoryMock.findById(platformId) } returns Optional.of(platform)

        assertThat(platformService.getCEXPlatformOrThrow(platformId)).isSameAs(platform)
        verify(exactly = 1) { platformRepositoryMock.findById(platformId) }
    }

    @Test
    fun `should throw NOT_FOUND when CEX platform id does not exist`() {
        every { platformRepositoryMock.findById(platformId) } returns Optional.empty()

        val exception = assertThrows<ResponseStatusException> {
            platformService.getCEXPlatformOrThrow(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Platform with id $platformId not found")
    }

    @Test
    fun `should throw NOT_FOUND when platform is not CEX`() {
        val platform = PlatformEntity(platformId, "LEDGER", "COLD_WALLET")

        every { platformRepositoryMock.findById(platformId) } returns Optional.of(platform)

        val exception = assertThrows<ResponseStatusException> {
            platformService.getCEXPlatformOrThrow(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("CEX Platform with id $platformId not found")
    }

    @Test
    fun `should update platform name and type`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")
        val command = PlatformCommand("coinbase", PlatformType.DEX)
        val savedPlatformSlot = slot<PlatformEntity>()

        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns platform
        every { platformRepositoryMock.hasAssociatedHoldings(platformId) } returns false
        every { platformRepositoryMock.findByNameIgnoreCaseAndIdNot("coinbase", platformId) } returns null
        every { platformRepositoryMock.save(capture(savedPlatformSlot)) } answers { firstArg() }

        val result = platformService.updatePlatform(platformId, command)

        assertThat(result.platform).isEqualTo(Platform(platformId, "COINBASE", PlatformType.DEX))
        assertThat(result.canEdit).isTrue()
        assertThat(result.canDelete).isTrue()
        assertThat(savedPlatformSlot.captured.name).isEqualTo("COINBASE")
        assertThat(savedPlatformSlot.captured.type).isEqualTo("DEX")
        verifySequence {
            platformRepositoryMock.findByIdForUpdate(platformId)
            platformRepositoryMock.hasAssociatedHoldings(platformId)
            platformRepositoryMock.findByNameIgnoreCaseAndIdNot("coinbase", platformId)
            platformRepositoryMock.save(savedPlatformSlot.captured)
        }
    }

    @Test
    fun `should allow updating type when platform name is unchanged`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")
        val command = PlatformCommand("BINANCE", PlatformType.DEX)

        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns platform
        every { platformRepositoryMock.hasAssociatedHoldings(platformId) } returns false
        every { platformRepositoryMock.save(platform) } returns platform

        val result = platformService.updatePlatform(platformId, command)

        assertThat(result.platform).isEqualTo(Platform(platformId, "BINANCE", PlatformType.DEX))
        verifySequence {
            platformRepositoryMock.findByIdForUpdate(platformId)
            platformRepositoryMock.hasAssociatedHoldings(platformId)
            platformRepositoryMock.save(platform)
        }
    }

    @Test
    fun `should skip duplicate lookup and save when update changes nothing`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")
        val command = PlatformCommand("binance", PlatformType.CEX)

        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns platform
        every { platformRepositoryMock.hasAssociatedHoldings(platformId) } returns false

        val result = platformService.updatePlatform(platformId, command)

        assertThat(result.platform).isEqualTo(Platform(platformId, "BINANCE", PlatformType.CEX))
        assertThat(result.canEdit).isTrue()
        assertThat(result.canDelete).isTrue()
        verifySequence {
            platformRepositoryMock.findByIdForUpdate(platformId)
            platformRepositoryMock.hasAssociatedHoldings(platformId)
        }
        verify(exactly = 0) { platformRepositoryMock.save(any()) }
    }

    @Test
    fun `should throw NOT_FOUND when updating a platform that does not exist`() {
        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns null

        val exception = assertThrows<ResponseStatusException> {
            platformService.updatePlatform(platformId, PlatformCommand("COINBASE", PlatformType.DEX))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(exception.reason).isEqualTo("Platform with id $platformId not found")
        verify(exactly = 0) { platformRepositoryMock.hasAssociatedHoldings(any()) }
        verify(exactly = 0) { platformRepositoryMock.save(any()) }
    }

    @Test
    fun `should not update platform with associated holdings`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")

        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns platform
        every { platformRepositoryMock.hasAssociatedHoldings(platformId) } returns true

        val exception = assertThrows<ResponseStatusException> {
            platformService.updatePlatform(platformId, PlatformCommand("COINBASE", PlatformType.DEX))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason)
            .isEqualTo("Platform with id $platformId has associated crypto holdings and cannot be updated")
        verify(exactly = 0) { platformRepositoryMock.findByNameIgnoreCaseAndIdNot(any(), any()) }
        verify(exactly = 0) { platformRepositoryMock.save(any()) }
    }

    @Test
    fun `should throw CONFLICT when updating platform with a duplicate name`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")
        val existingPlatform = PlatformEntity(UUID.randomUUID(), "COINBASE", "CEX")

        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns platform
        every { platformRepositoryMock.hasAssociatedHoldings(platformId) } returns false
        every {
            platformRepositoryMock.findByNameIgnoreCaseAndIdNot("coinbase", platformId)
        } returns existingPlatform

        val exception = assertThrows<ResponseStatusException> {
            platformService.updatePlatform(platformId, PlatformCommand("coinbase", PlatformType.DEX))
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).isEqualTo("Platform with name 'COINBASE' already exists")
        verify(exactly = 0) { platformRepositoryMock.save(any()) }
    }

    @Test
    fun `should delete platform without associated holdings`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")

        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns platform
        every { platformRepositoryMock.hasAssociatedHoldings(platformId) } returns false
        justRun { platformRepositoryMock.delete(platform) }

        platformService.deletePlatform(platformId)

        verify(exactly = 1) { platformRepositoryMock.findByIdForUpdate(platformId) }
        verify(exactly = 1) { platformRepositoryMock.hasAssociatedHoldings(platformId) }
        verify(exactly = 1) { platformRepositoryMock.delete(platform) }
    }

    @Test
    fun `should not delete platform with associated holdings`() {
        val platform = PlatformEntity(platformId, "BINANCE", "CEX")

        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns platform
        every { platformRepositoryMock.hasAssociatedHoldings(platformId) } returns true

        val exception = assertThrows<ResponseStatusException> {
            platformService.deletePlatform(platformId)
        }

        assertThat(exception.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(exception.reason).isEqualTo("Platform with id $platformId has associated crypto holdings and cannot be deleted")
        verify(exactly = 1) { platformRepositoryMock.findByIdForUpdate(platformId) }
        verify(exactly = 1) { platformRepositoryMock.hasAssociatedHoldings(platformId) }
        verify(exactly = 0) { platformRepositoryMock.delete(any()) }
    }

    @Test
    fun `should do nothing when deleting a platform that does not exist`() {
        every { platformRepositoryMock.findByIdForUpdate(platformId) } returns null

        platformService.deletePlatform(platformId)

        verify(exactly = 1) { platformRepositoryMock.findByIdForUpdate(platformId) }
        verify(exactly = 0) { platformRepositoryMock.hasAssociatedHoldings(any()) }
        verify(exactly = 0) { platformRepositoryMock.delete(any()) }
    }
}
