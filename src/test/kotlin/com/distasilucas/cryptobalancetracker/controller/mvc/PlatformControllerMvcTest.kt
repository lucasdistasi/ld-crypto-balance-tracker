package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.PlatformController
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.PlatformType
import com.distasilucas.cryptobalancetracker.model.command.PlatformCommand
import com.distasilucas.cryptobalancetracker.service.PlatformService
import com.ninjasquad.springmockk.MockkBean
import io.mockk.checkUnnecessaryStub
import io.mockk.confirmVerified
import io.mockk.every
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import org.springframework.web.server.ResponseStatusException
import java.util.UUID

private const val PLATFORMS_ENDPOINT = "/v1/platforms"
private const val PLATFORM_ID = "123e4567-e89b-12d3-a456-426614174000"

@ExtendWith(SpringExtension::class)
@WebMvcTest(PlatformController::class)
class PlatformControllerMvcTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockkBean
    private lateinit var platformServiceMock: PlatformService

    @AfterEach
    fun enforceStrictMocking() {
        confirmVerified(platformServiceMock)
        checkUnnecessaryStub(platformServiceMock)
    }

    @Test
    fun `should get platform by ID with status 200`() {
        val expectedJson = """
            {
              "id": "$PLATFORM_ID",
              "name": "BINANCE",
              "type": "CEX",
              "canEdit": false,
              "canDelete": false
            }
        """

        every {
            platformServiceMock.getPlatformEntityByIdOrThrow(UUID.fromString(PLATFORM_ID))
        } returns PlatformEntity(UUID.fromString(PLATFORM_ID), "BINANCE", "CEX")
        every { platformServiceMock.hasAssociatedHoldings(UUID.fromString(PLATFORM_ID)) } returns true

        mockMvc.get("$PLATFORMS_ENDPOINT/$PLATFORM_ID").andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify { platformServiceMock.getPlatformEntityByIdOrThrow(UUID.fromString(PLATFORM_ID)) }
        verify { platformServiceMock.hasAssociatedHoldings(UUID.fromString(PLATFORM_ID)) }
    }

    @Test
    fun `should return 404 when platform ID does not exist`() {
        val expectedJson = """
            {
              "title": "Not Found",
              "status": 404,
              "detail": "Platform with id $PLATFORM_ID not found",
              "errors": ["Platform with id $PLATFORM_ID not found"]
            }
        """

        every {
            platformServiceMock.getPlatformEntityByIdOrThrow(UUID.fromString(PLATFORM_ID))
        } throws ResponseStatusException(HttpStatus.NOT_FOUND, "Platform with id $PLATFORM_ID not found")

        mockMvc.get("$PLATFORMS_ENDPOINT/$PLATFORM_ID").andExpect {
            status { isNotFound() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify { platformServiceMock.getPlatformEntityByIdOrThrow(UUID.fromString(PLATFORM_ID)) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-uuid", "123"])
    fun `should return 400 with the invalid UUID detail when getting a platform`(invalidId: String) {
        val message = "Invalid value $invalidId for id"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$message",
              "errors": ["$message"]
            }
        """

        mockMvc.get("$PLATFORMS_ENDPOINT/$invalidId").andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should get all platforms with status 200`() {
        val expectedJson = """
            [
              {
                "id":"$PLATFORM_ID",
                "name":"BINANCE",
                "type":"CEX",
                "canEdit":false,
                "canDelete":false
              },
              {
                "id":"223e4567-e89b-12d3-a456-426614174000",
                "name":"LEDGER",
                "type":"COLD_WALLET",
                "canEdit":true,
                "canDelete":true
              }
            ]
        """

        every {
            platformServiceMock.getAllPlatforms()
        } returns listOf(
            PlatformEntity(UUID.fromString(PLATFORM_ID), "BINANCE", "CEX"),
            PlatformEntity(UUID.fromString("223e4567-e89b-12d3-a456-426614174000"), "LEDGER", "COLD_WALLET")
        )
        every {
            platformServiceMock.findPlatformIdsWithAssociatedHoldings(
                listOf(UUID.fromString(PLATFORM_ID), UUID.fromString("223e4567-e89b-12d3-a456-426614174000"))
            )
        } returns setOf(UUID.fromString(PLATFORM_ID))

        mockMvc.get(PLATFORMS_ENDPOINT).andExpect {
            status { isOk() }
            content {
                json(expectedJson, JsonCompareMode.STRICT)
            }
        }

        verify { platformServiceMock.getAllPlatforms() }
        verify {
            platformServiceMock.findPlatformIdsWithAssociatedHoldings(
                listOf(UUID.fromString(PLATFORM_ID), UUID.fromString("223e4567-e89b-12d3-a456-426614174000"))
            )
        }
    }

    @Test
    fun `should return no content when there are no platforms`() {
        every { platformServiceMock.getAllPlatforms() } returns emptyList()

        mockMvc.get(PLATFORMS_ENDPOINT).andExpect {
            status { isNoContent() }
            content { string("") }
        }

        verify { platformServiceMock.getAllPlatforms() }
    }

    @Test
    fun `should delete platform with status 204`() {
        every { platformServiceMock.deletePlatform(UUID.fromString(PLATFORM_ID)) } returns Unit

        mockMvc.delete("$PLATFORMS_ENDPOINT/$PLATFORM_ID").andExpect {
            status { isNoContent() }
            content { string("") }
        }

        verify { platformServiceMock.deletePlatform(UUID.fromString(PLATFORM_ID)) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-uuid", "123"])
    fun `should return 400 with the invalid UUID detail when deleting a platform`(invalidId: String) {
        val message = "Invalid value $invalidId for id"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$message",
              "errors": ["$message"]
            }
        """

        mockMvc.delete("$PLATFORMS_ENDPOINT/$invalidId").andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should update platform with status 200`() {
        val command = PlatformCommand("coinbase", PlatformType.DEX)
        val expectedJson = """
            {
              "id": "$PLATFORM_ID",
              "name": "COINBASE",
              "type": "DEX",
              "canEdit": true,
              "canDelete": true
            }
        """

        every {
            platformServiceMock.updatePlatform(UUID.fromString(PLATFORM_ID), command)
        } returns PlatformEntity(UUID.fromString(PLATFORM_ID), "coinbase", "DEX")
        every { platformServiceMock.hasAssociatedHoldings(UUID.fromString(PLATFORM_ID)) } returns false

        mockMvc.put("$PLATFORMS_ENDPOINT/$PLATFORM_ID") {
            contentType = APPLICATION_JSON
            content = """
                {
                  "name": "coinbase",
                  "type": "DEX"
                }
            """
        }.andExpect {
            status { isOk() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify { platformServiceMock.updatePlatform(UUID.fromString(PLATFORM_ID), command) }
        verify { platformServiceMock.hasAssociatedHoldings(UUID.fromString(PLATFORM_ID)) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["not-a-uuid", "123"])
    fun `should return 400 with the invalid UUID detail when updating a platform`(invalidId: String) {
        val message = "Invalid value $invalidId for id"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$message",
              "errors": ["$message"]
            }
        """

        mockMvc.put("$PLATFORMS_ENDPOINT/$invalidId") {
            contentType = APPLICATION_JSON
            content = """{"name":"coinbase","type":"DEX"}"""
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["binance", "OKX", "Coinbase", "Kraken", "Gate Io"])
    fun `should save platform with status 201`(platformName: String) {
        val payload = """
            {
                "name": "$platformName",
                "type": "CEX"
            }
        """
        val expectedJson = """
           {
             "id": "$PLATFORM_ID",
             "name": "${platformName.uppercase()}",
             "type": "CEX",
             "canEdit": true,
             "canDelete": true
           } 
        """
        val platformCommand = PlatformCommand(platformName, PlatformType.CEX)

        every {
            platformServiceMock.savePlatform(platformCommand)
        } returns PlatformEntity(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"), platformName, "CEX")
        every {
            platformServiceMock.hasAssociatedHoldings(UUID.fromString(PLATFORM_ID))
        } returns false

        mockMvc.post(PLATFORMS_ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isCreated() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify { platformServiceMock.savePlatform(platformCommand) }
        verify { platformServiceMock.hasAssociatedHoldings(UUID.fromString(PLATFORM_ID)) }
    }

    @ParameterizedTest
    @EnumSource(PlatformType::class)
    fun `should save platform with each supported type`(platformType: PlatformType) {
        val payload = """
            {
                "name": "Binance",
                "type": "${platformType.name}"
            }
        """
        val expectedJson = """
            {
              "id": "$PLATFORM_ID",
              "name": "BINANCE",
              "type": "${platformType.name}",
              "canEdit": true,
              "canDelete": true
            }
        """
        val platformCommand = PlatformCommand("Binance", platformType)

        every {
            platformServiceMock.savePlatform(platformCommand)
        } returns PlatformEntity(UUID.fromString(PLATFORM_ID), "Binance", platformType.name)
        every { platformServiceMock.hasAssociatedHoldings(UUID.fromString(PLATFORM_ID)) } returns false

        mockMvc.post(PLATFORMS_ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isCreated() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }

        verify { platformServiceMock.savePlatform(platformCommand) }
        verify { platformServiceMock.hasAssociatedHoldings(UUID.fromString(PLATFORM_ID)) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["INVALID", "hot_wallet", "HOT WALLET"])
    fun `should fail with status 400 when type is not supported`(platformType: String) {
        val payload = """
            {
                "name": "Binance",
                "type": "$platformType"
            }
        """
        val expectedMessage =
            "Value '$platformType' is not valid for field 'type'. Allowed values: HOT_WALLET, COLD_WALLET, CEX, DEX"
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "$expectedMessage",
              "errors": ["$expectedMessage"]
            }
        """

        mockMvc.post(PLATFORMS_ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should fail with status 400 when type is missing`() {
        val payload = """
            {
                "name": "Binance"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "JSON structure does not match expected type",
              "errors": ["JSON structure does not match expected type"]
            }
        """

        mockMvc.post(PLATFORMS_ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["Coinbase!", "Coin#base"])
    fun `should fail with status 400 when saving platform with invalid @Pattern`(platformName: String) {
        val payload = """
            {
                "name": "$platformName",
                "type": "CEX"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": [
                "Platform name contains invalid characters"
              ]
            }
        """

        mockMvc.post(PLATFORMS_ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["  ", ""])
    fun `should fail with status 400 with 3 error messages when saving blank or empty platform`(platformName: String) {
        val payload = """
            {
                "name": "$platformName",
                "type": "CEX"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": [
                "Platform name cannot be null or blank",
                "Platform name contains invalid characters",
                "Platform name must be between 1 and 64 characters"
              ]
            }
        """

        mockMvc.post(PLATFORMS_ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }

    @Test
    fun `should fail with status 400 with 1 message when saving null platform name`() {
        val payload = """
            {
                "name": ${null},
                "type": "CEX"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "errors": [
                "Platform name cannot be null or blank"
              ]
            }
        """

        mockMvc.post(PLATFORMS_ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isBadRequest() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
    }
}
