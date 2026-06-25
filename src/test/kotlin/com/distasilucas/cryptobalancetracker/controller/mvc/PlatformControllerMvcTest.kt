package com.distasilucas.cryptobalancetracker.controller.mvc

import com.distasilucas.cryptobalancetracker.controller.PlatformController
import com.distasilucas.cryptobalancetracker.entity.PlatformEntity
import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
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
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType.APPLICATION_JSON
import org.springframework.test.context.junit.jupiter.SpringExtension
import org.springframework.test.json.JsonCompareMode
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post
import java.util.*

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

    @ParameterizedTest
    @ValueSource(strings = ["binance", "OKX", "Coinbase", "Kraken", "Gate Io"])
    fun `should save platform with status 201`(platformName: String) {
        val payload = """
            {
                "name": "$platformName"
            }
        """
        val expectedJson = """
           {
             "id": "$PLATFORM_ID",
             "name": "${platformName.uppercase()}"
           } 
        """
        val platformRequest = PlatformRequest(platformName)

        every {
            platformServiceMock.savePlatform(platformRequest)
        } returns PlatformEntity(UUID.fromString("123e4567-e89b-12d3-a456-426614174000"), platformName.uppercase())

        mockMvc.post(PLATFORMS_ENDPOINT) {
            contentType = APPLICATION_JSON
            content = payload
        }.andExpect {
            status { isCreated() }
            content { json(expectedJson, JsonCompareMode.STRICT) }
        }
        verify { platformServiceMock.savePlatform(platformRequest) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["Coinbase!", "Coin#base"])
    fun `should fail with status 400 when saving platform with invalid @Pattern`(platformName: String) {
        val payload = """
            {
                "name": "$platformName"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "/v1/platforms",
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
                "name": "$platformName"
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "/v1/platforms",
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
                "name": ${null}
            }
        """
        val expectedJson = """
            {
              "title": "Bad Request",
              "status": 400,
              "detail": "Validation failed for request body",
              "instance": "/v1/platforms",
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