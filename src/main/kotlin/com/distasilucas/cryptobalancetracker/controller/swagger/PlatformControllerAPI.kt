package com.distasilucas.cryptobalancetracker.controller.swagger

import com.distasilucas.cryptobalancetracker.model.request.PlatformRequest
import com.distasilucas.cryptobalancetracker.model.response.ErrorResponse
import com.distasilucas.cryptobalancetracker.model.response.PlatformResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.ArraySchema
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import java.util.UUID

@Tag(name = "Platform Controller", description = "API endpoints for platform management")
interface PlatformControllerAPI {

    @Operation(summary = "Get platform by ID")
    @ApiResponse(
        responseCode = "200",
        description = "Platform returned successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PlatformResponse::class),
            examples = [ExampleObject(
                value = """
                {
                  "id": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                  "name": "Binance",
                  "type": "CEX"
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "404",
        description = "Platform not found",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                {
                  "type": "about:blank",
                  "title": "Not Found",
                  "status": 404,
                  "detail": "Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 not found",
                  "errors": ["Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 not found"]
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                {
                  "type": "about:blank",
                  "title": "Internal Server Error",
                  "status": 500,
                  "detail": "An unknown error occurred",
                  "instance": "/v1/platforms/3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                  "errors": ["An unknown error occurred"]
                }
                """
            )]
        )]
    )
    fun getPlatformById(id: UUID): ResponseEntity<PlatformResponse>

    @Operation(summary = "Get all platforms")
    @ApiResponse(
        responseCode = "200",
        description = "All platforms returned successfully",
        content = [Content(
            mediaType = "application/json",
            array = ArraySchema(schema = Schema(implementation = PlatformResponse::class)),
            examples = [ExampleObject(
                value = """
                [
                  {
                    "id": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                    "name": "Binance",
                    "type": "CEX"
                  }
                ]
                """
            )]
        )]
    )
    @ApiResponse(responseCode = "204", description = "No platforms exist")
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                {
                  "type": "about:blank",
                  "title": "Internal Server Error",
                  "status": 500,
                  "detail": "An unknown error occurred",
                  "instance": "/v1/platforms",
                  "errors": ["An unknown error occurred"]
                }
                """
            )]
        )]
    )
    fun getAllPlatforms(): ResponseEntity<List<PlatformResponse>>

    @Operation(summary = "Save platform")
    @ApiResponse(
        responseCode = "201",
        description = "Platform created successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PlatformResponse::class),
            examples = [ExampleObject(
                value = """
                {
                  "id": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                  "name": "Binance",
                  "type": "CEX"
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid platform request",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                {
                  "type": "about:blank",
                  "title": "Bad Request",
                  "status": 400,
                  "detail": "Invalid fields.",
                  "instance": "/v1/platforms",
                  "errors": ["Platform name cannot be null or blank"]
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "409",
        description = "Platform already exists",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                {
                  "type": "about:blank",
                  "title": "Conflict",
                  "status": 409,
                  "detail": "Platform already exists.",
                  "instance": "/v1/platforms",
                  "errors": ["Platform with name 'Binance' already exists"]
                }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                {
                  "type": "about:blank",
                  "title": "Internal Server Error",
                  "status": 500,
                  "detail": "An unknown error occurred",
                  "instance": "/v1/platforms",
                  "errors": ["An unknown error occurred"]
                }
                """
            )]
        )]
    )
    fun savePlatform(@Valid platformRequest: PlatformRequest): ResponseEntity<PlatformResponse>

    @Operation(summary = "Update platform")
    @ApiResponse(
        responseCode = "200",
        description = "Platform updated successfully",
        content = [Content(
            mediaType = "application/json",
            schema = Schema(implementation = PlatformResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "id": "3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                      "name": "COINBASE",
                      "type": "DEX"
                    }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid platform ID or request",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
        )]
    )
    @ApiResponse(
        responseCode = "404",
        description = "Platform not found",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Not Found",
                      "status": 404,
                      "detail": "Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 not found",
                      "errors": ["Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 not found"]
                    }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "409",
        description = "Platform has holdings or the requested name already exists",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [
                ExampleObject(
                    name = "Platform has holdings",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 has associated crypto holdings and cannot be updated",
                          "errors": ["Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 has associated crypto holdings and cannot be updated"]
                        }
                    """
                ),
                ExampleObject(
                    name = "Duplicate platform name",
                    value = """
                        {
                          "type": "about:blank",
                          "title": "Conflict",
                          "status": 409,
                          "detail": "Platform with name 'COINBASE' already exists",
                          "errors": ["Platform with name 'COINBASE' already exists"]
                        }
                    """
                )
            ]
        )]
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Internal Server Error",
                      "status": 500,
                      "detail": "An unknown error occurred",
                      "instance": "/v1/platforms/3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                      "errors": ["An unknown error occurred"]
                    }
                """
            )]
        )]
    )
    fun updatePlatform(id: UUID, @Valid platformRequest: PlatformRequest): ResponseEntity<PlatformResponse>

    @Operation(summary = "Delete platform")
    @ApiResponse(responseCode = "204", description = "Platform deleted or already absent")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid platform ID",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
        )]
    )
    @ApiResponse(
        responseCode = "409",
        description = "Platform has crypto holdings and cannot be deleted",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Conflict",
                      "status": 409,
                      "detail": "Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 has associated crypto holdings and cannot be deleted",
                      "errors": ["Platform with id 3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60 has associated crypto holdings and cannot be deleted"]
                    }
                """
            )]
        )]
    )
    @ApiResponse(
        responseCode = "500",
        description = "Unknown error",
        content = [Content(
            mediaType = "application/problem+json",
            schema = Schema(implementation = ErrorResponse::class),
            examples = [ExampleObject(
                value = """
                    {
                      "type": "about:blank",
                      "title": "Internal Server Error",
                      "status": 500,
                      "detail": "An unknown error occurred",
                      "instance": "/v1/platforms/3f1d4e8a-4b2c-4d9e-9f3a-1c2b3d4e5f60",
                      "errors": ["An unknown error occurred"]
                    }
                """
            )]
        )]
    )
    fun deletePlatform(id: UUID): ResponseEntity<Unit>
}
